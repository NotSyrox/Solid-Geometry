package com.solidgeometry.game;

import godot.annotation.Export;
import godot.annotation.Register;
import godot.annotation.Script;
import godot.api.*;
import godot.core.Key;
import godot.core.NodePath;
import godot.core.StringName;
import godot.core.Transform3D;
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

	public static final double DEFAULT_SPEED = 10.0;
	public static final double DEFAULT_JUMP_VELOCITY = 4.5;

	private double speed = DEFAULT_SPEED;
	private final double jumpVelocity = DEFAULT_JUMP_VELOCITY;
	private boolean isCrouching = false;

	protected static final double DEFAULT_DISTANCE_FOV = 5.0;
	private POV currentPov = POV.FIRST_PERSON;

	private static final StringName ACTION_CROUCH = new StringName("crouch");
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
		GD.print("Ready finished! Box height = " + initialBoxHeight + ", isOnFloor = " + isOnFloor());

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

		// Handle crouch
		if (Input.isActionJustPressed(ACTION_CROUCH)) {
			isCrouching = true;
			Vector3 s = getScale();
			s.setY(s.getY() - 0.25);
			setScale(s);
			speed -= 4.0;
		}

		if (Input.isActionJustReleased(ACTION_CROUCH)) {
			isCrouching = false;
			Vector3 s = getScale();
			s.setY(s.getY() + 0.25);
			setScale(s);
			speed += 4.0;
		}

		// Handle jump
		if (Input.isActionJustPressed(ACTION_SPACE) && isOnFloor()) {
			velocity.setY(jumpVelocity);
		}

		// Handle camera POV toggle
		if (Input.isActionJustPressed(ACTION_CAMERA_TOGGLE)) {
			currentPov = currentPov.next();
			springArm.setLength((float) currentPov.springLength);

			Vector3 camRot = camera.getRotation();
			camRot.setY(currentPov.cameraRotationAngle);
			camera.setRotation(camRot);

			hitboxOutline.setVisible(!currentPov.showCrosshair);
			control.setVisible(currentPov.showCrosshair);
		}

		// Handle movement and deceleration
		Vector2 inputDir = Input.getVector(ACTION_LEFT, ACTION_RIGHT, ACTION_FORWARD, ACTION_BACKWARD);
		Vector3 rawDir = new Vector3(inputDir.getX(), 0.0, inputDir.getY());
		Vector3 direction = getTransform().getBasis().times(rawDir).normalized();

		if (direction.lengthSquared() > 0.0) {
			velocity.setX(direction.getX() * speed);
			velocity.setZ(direction.getZ() * speed);
		} else {
			velocity.setX(moveTowardZero(velocity.getX(), speed));
			velocity.setZ(moveTowardZero(velocity.getZ(), speed));
		}

		// Disable to remove the fixed position of the Collision3D
		collisionShape.setGlobalRotation(Vector3.Companion.getZERO());

		setVelocity(velocity);
		moveAndSlide();
	}

	private double moveTowardZero(double current, double maxDelta) {
		if (Math.abs(current) <= maxDelta) {
			return 0.0;
		}
		return current - Math.signum(current) * maxDelta;
	}
}
