package com.solidgeometry.game;

import godot.annotation.Export;
import godot.annotation.Register;
import godot.annotation.Script;
import godot.api.*;
import godot.core.Key;
import godot.core.NodePath;
import godot.core.StringName;
import godot.core.Vector2;
import godot.core.Vector3;
import godot.global.GD;
import org.jetbrains.annotations.Nullable;

@Script
public class Player extends CharacterBody3D {

	private SpringArm3D springArm;
	private Camera3D camera;
	private Control control;
	private CollisionShape3D collisionShape;
	private BoxShape3D boxShape;
	private Node3D visualModel;
	private HitboxOutline hitboxOutline;

	public static final double CROUCH_HEIGHT_MULTIPLIER = 0.75;

	private double initialBoxHeight;
	private double initialShapeY;
	private double initialArmY;
	private double initialVisualScaleY;
	private double initialVisualY;

	@Export
	public double mouseSensitivity = 0.003;

	public static final double GROUND_ACCELERATION = 60.0;
	public static final double GROUND_FRICTION = 30.0;
	public static final double AIR_ACCELERATION = 20.0;
	public static final double AIR_FRICTION = 10.0;
	public static final double DEFAULT_SPEED = 8;
	public static final double DEFAULT_JUMP_VELOCITY = 4.5;

	private double speed = DEFAULT_SPEED;
	private final double jumpVelocity = DEFAULT_JUMP_VELOCITY;
	private boolean isSprinting = false;
	private boolean isCrouching = false;

	protected static final double DEFAULT_DISTANCE_FOV = 5.0;
	private POV currentPov = POV.FIRST_PERSON;

	private static final StringName ACTION_CROUCH = new StringName("crouch");
	private static final StringName ACTION_SPRINT = new StringName("sprint");
	private static final StringName ACTION_SPACE = new StringName("space");
	private static final StringName ACTION_CAMERA_TOGGLE = new StringName("camera_toggle");
	private static final StringName ACTION_LEFT = new StringName("left");
	private static final StringName ACTION_RIGHT = new StringName("right");
	private static final StringName ACTION_FORWARD = new StringName("forward");
	private static final StringName ACTION_BACKWARD = new StringName("backward");

	@Register
	@Override
	public void _ready() {
		springArm = (SpringArm3D) getNode(new NodePath("SpringArm3D"));
		camera = (Camera3D) getNode(new NodePath("SpringArm3D/Camera3D"));
		control = (Control) getNode(new NodePath("CanvasLayer/Control"));
		collisionShape = (CollisionShape3D) getNode(new NodePath("CollisionShape3D"));
		boxShape = (BoxShape3D) collisionShape.getShape();

		initialBoxHeight = boxShape.getSize().getY();
		initialShapeY = collisionShape.getPosition().getY();
		initialArmY = springArm.getPosition().getY();

		if (hasNode(new NodePath("MeshInstance3D"))) {
			visualModel = (Node3D) getNode(new NodePath("MeshInstance3D"));
			initialVisualScaleY = visualModel.getScale().getY();
			initialVisualY = visualModel.getPosition().getY();
		}

		Input.setMouseMode(Input.MouseMode.CAPTURED);
		springArm.addExcludedObject(getRid());
		springArm.setLength((float) currentPov.springLength);

		hitboxOutline = new HitboxOutline();
		collisionShape.addChild(hitboxOutline);
		hitboxOutline.setVisible(false);
	}

	@Register
	@Override
	public void _unhandledInput(@Nullable InputEvent event) {
		if (event instanceof InputEventMouseMotion mouseMotion) {
			rotateY((float) (-mouseMotion.getRelative().getX() * mouseSensitivity));

			Vector3 armRot = springArm.getRotation();
			double newX = armRot.getX() - mouseMotion.getRelative().getY() * mouseSensitivity;
			double minX = Math.toRadians(-60.0);
			double maxX = Math.toRadians(45.0);
			armRot.setX(Math.max(minX, Math.min(maxX, newX)));
			springArm.setRotation(armRot);
		}

		if (Input.isKeyPressed(Key.ESCAPE)) {
			SceneTree tree = getTree();
			if (tree != null) {
				tree.quit();
			}
		}
	}

	@Register
	@Override
	public void _physicsProcess(double delta) {
		Vector3 velocity = getVelocity();

		// Add gravity
		if (!isOnFloor()) {
			Vector3 gravity = getGravity();
			velocity.setX(velocity.getX() + gravity.getX() * delta);
			velocity.setY(velocity.getY() + gravity.getY() * delta);
			velocity.setZ(velocity.getZ() + gravity.getZ() * delta);
		}

		// Handle crouch safely via state check
		boolean wantsToCrouch = Input.isActionPressed(ACTION_CROUCH);
		if (wantsToCrouch && !isCrouching) {
			isCrouching = true;
			Vector3 s = getScale();
			s.setY(s.getY() - 0.25);
			setScale(s);
		} else if (!wantsToCrouch && isCrouching) {
			isCrouching = false;
			Vector3 s = getScale();
			s.setY(s.getY() + 0.25);
			setScale(s);
		}

		// Handle sprint safely (disabled while crouching)
		isSprinting = Input.isActionPressed(ACTION_SPRINT) && !isCrouching;

		// Set exact speed in one line
		speed = isCrouching ? (DEFAULT_SPEED - 4.0) : (isSprinting ? (DEFAULT_SPEED + 2.0) : DEFAULT_SPEED);


		// Handle jump
		if (Input.isActionJustPressed(ACTION_SPACE) && isOnFloor()) {
			velocity.setY(jumpVelocity);
		}

		// Handle camera POV toggle, crosshair toggle, and hitbox toggle
		if (Input.isActionJustPressed(ACTION_CAMERA_TOGGLE)) {
			currentPov = currentPov.next();
			springArm.setLength((float) currentPov.springLength);

			Vector3 camRot = camera.getRotation();
			camRot.setY(currentPov.cameraRotationAngle);
			camera.setRotation(camRot);

			hitboxOutline.setVisible(!currentPov.showCrosshair);
			control.setVisible(currentPov.showCrosshair);
		}

		// Handle movement with smooth ramp-up acceleration
		Vector2 inputDir = Input.getVector(ACTION_LEFT, ACTION_RIGHT, ACTION_FORWARD, ACTION_BACKWARD);
		Vector3 rawDir = new Vector3(inputDir.getX(), 0.0, inputDir.getY());
		Vector3 direction = getTransform().getBasis().times(rawDir).normalized();

		Vector2 horizontalVel = new Vector2(velocity.getX(), velocity.getZ());

		if (direction.lengthSquared() > 0.0) {
			double accel = isOnFloor() ? GROUND_ACCELERATION : AIR_ACCELERATION;
			Vector2 targetVel = new Vector2(direction.getX() * speed, direction.getZ() * speed);
			horizontalVel = horizontalVel.moveToward(targetVel, accel * delta);
		} else {
			double friction = isOnFloor() ? GROUND_FRICTION : AIR_FRICTION;
			horizontalVel = horizontalVel.moveToward(Vector2.Companion.getZERO(), friction * delta);
		}

		velocity.setX(horizontalVel.getX());
		velocity.setZ(horizontalVel.getY());

		collisionShape.setGlobalRotation(Vector3.Companion.getZERO());

		setVelocity(velocity);
		moveAndSlide();
	}

	private double moveToward(double current, double target, double maxDelta) {
		if (Math.abs(target - current) <= maxDelta) {
			return target;
		}
		return current + Math.signum(target - current) * maxDelta;
	}
}
