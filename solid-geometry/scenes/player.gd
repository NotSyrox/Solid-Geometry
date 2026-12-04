extends CharacterBody3D

@onready var spring_arm_3d: SpringArm3D = $SpringArm3D
@onready var camera_3d: Camera3D = $SpringArm3D/Camera3D

@export var mouse_sensitivity: float = 0.003
const SPEED = 5.0
const JUMP_VELOCITY = 4.5

var defaultDistanceFOV = 5
var currentPov: POV = POV.FirstPerson

# 1 for First person, 2 for Third person POV.
enum POV { 
	FirstPerson, 
	ThirdPerson
}

func nextPov(curPov: POV):
	curPov = ((curPov + 1) % POV.size()) as POV
	return curPov

func _ready() -> void:
	Input.mouse_mode = Input.MOUSE_MODE_CAPTURED
	spring_arm_3d.add_excluded_object(self.get_rid())

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventMouseMotion:
		rotate_y(-event.relative.x * mouse_sensitivity)
		spring_arm_3d.rotation.x -= event.relative.y * mouse_sensitivity
		spring_arm_3d.rotation.x = clamp(spring_arm_3d.rotation.x, deg_to_rad(-60), deg_to_rad(45))

func _physics_process(delta: float) -> void:
	# Add the gravity.
	if not is_on_floor():
		velocity += get_gravity() * delta

	# Handle jump.
	if Input.is_action_just_pressed("space") and is_on_floor():
		velocity.y = JUMP_VELOCITY
	
	if Input.is_action_just_pressed("camera_toggle"):
		currentPov = nextPov(currentPov)
		match currentPov:
			POV.FirstPerson:
				spring_arm_3d.spring_length = 0
			POV.ThirdPerson:
				spring_arm_3d.spring_length = defaultDistanceFOV
		
	# Get the input direction and handle the movement/deceleration.
	# As good practice, you should replace UI actions with custom gameplay actions.
	var input_dir := Input.get_vector("left", "right", "forward", "backward")
	var direction := (transform.basis * Vector3(input_dir.x, 0, input_dir.y)).normalized()
	if direction:
		velocity.x = direction.x * SPEED
		velocity.z = direction.z * SPEED
	else:
		velocity.x = move_toward(velocity.x, 0, SPEED)
		velocity.z = move_toward(velocity.z, 0, SPEED)

	move_and_slide()
