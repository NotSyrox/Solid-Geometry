extends CharacterBody3D

@onready var spring_arm: SpringArm3D = $SpringArm3D
@onready var camera: Camera3D = $SpringArm3D/Camera3D

@export var standing_height: float = 2.0
@export var mouse_sensitivity: float = 0.003


const DEFAULT_SPEED = 10
const DEFAULT_JUMP_VELOCITY = 4.5

var speed = DEFAULT_SPEED
var jumpVelocity = DEFAULT_JUMP_VELOCITY

var defaultDistanceFOV = 5
var currentPov: POV = POV.FirstPerson

enum POV { 
	FirstPerson, 
	ThirdPerson
}

func nextPov(curPov: POV):
	curPov = ((curPov + 1) % POV.size()) as POV
	return curPov

func _ready() -> void:
	Input.mouse_mode = Input.MOUSE_MODE_CAPTURED
	spring_arm.add_excluded_object(self.get_rid())

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventMouseMotion:
		rotate_y(-event.relative.x * mouse_sensitivity)
		spring_arm.rotation.x -= event.relative.y * mouse_sensitivity
		spring_arm.rotation.x = clamp(spring_arm.rotation.x, deg_to_rad(-60), deg_to_rad(45))

	if Input.is_key_pressed(KEY_ESCAPE):
		get_tree().quit()

func _physics_process(delta: float) -> void:
	# Add the gravity.
	if not is_on_floor():
		velocity += get_gravity() * delta
		
	if Input.is_action_just_pressed("crouch"):
		scale.y -= 0.25
		speed -= 4

	if Input.is_action_just_released("crouch"):
		scale.y += 0.25
		speed += 4

	# Handle jump.
	if Input.is_action_just_pressed("space") and is_on_floor():
		velocity.y = jumpVelocity
	
	if Input.is_action_just_pressed("camera_toggle"):
		currentPov = nextPov(currentPov)
		match currentPov:
			POV.FirstPerson:
				spring_arm.spring_length = 0
			POV.ThirdPerson:
				spring_arm.spring_length = defaultDistanceFOV
		
	# Get the input direction and handle the movement/deceleration.
	# As good practice, you should replace UI actions with custom gameplay actions.
	var input_dir := Input.get_vector("left", "right", "forward", "backward")
	var direction := (transform.basis * Vector3(input_dir.x, 0, input_dir.y)).normalized()
	if direction:
		velocity.x = direction.x * speed
		velocity.z = direction.z * speed
	else:
		velocity.x = move_toward(velocity.x, 0, speed)
		velocity.z = move_toward(velocity.z, 0, speed)

	move_and_slide()
