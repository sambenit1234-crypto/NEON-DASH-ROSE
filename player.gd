extends CharacterBody3D

@export var speed := 5.0
@export var sprint_speed := 8.0
@export var jump_force := 5.0
@export var gravity := 16.0

var camera_yaw := 0.0
var camera_pitch := -0.18
var model: Node3D
var animation_player: AnimationPlayer
var camera: Camera3D
var spring: SpringArm3D
var anim_state := ""

func _ready() -> void:
	Input.mouse_mode = Input.MOUSE_MODE_CAPTURED
	var model_scene: PackedScene = load("res://assets/jungle-explorer-rigged.glb")
	if model_scene:
		model = model_scene.instantiate()
		model.scale = Vector3.ONE
		add_child(model)
		animation_player = model.find_child("AnimationPlayer", true, false) as AnimationPlayer
		if animation_player:
			_play_first(["idle", "Idle", "walk"])
	var pivot := Node3D.new()
	pivot.name = "CameraPivot"
	pivot.position = Vector3(0, 1.45, 0)
	add_child(pivot)
	spring = SpringArm3D.new()
	spring.spring_length = 4.6
	spring.margin = 0.2
	pivot.add_child(spring)
	camera = Camera3D.new()
	camera.current = true
	camera.fov = 72
	spring.add_child(camera)

func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventMouseMotion and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED:
		camera_yaw -= event.relative.x * 0.003
		camera_pitch = clamp(camera_pitch - event.relative.y * 0.002, -0.75, 0.25)
		rotation.y = camera_yaw
		spring.rotation.x = camera_pitch
	if event is InputEventKey and event.keycode == KEY_ESCAPE and event.pressed:
		Input.mouse_mode = Input.MOUSE_MODE_VISIBLE

func _physics_process(delta: float) -> void:
	if not is_on_floor():
		velocity.y -= gravity * delta
	elif Input.is_action_just_pressed("jump"):
		velocity.y = jump_force

	var input_vector := Input.get_vector("left", "right", "forward", "back")
	var basis := global_transform.basis
	var direction := (basis.x * input_vector.x + basis.z * input_vector.y)
	direction.y = 0
	direction = direction.normalized()
	var target_speed := sprint_speed if Input.is_action_pressed("sprint") else speed
	velocity.x = direction.x * target_speed
	velocity.z = direction.z * target_speed
	if direction.length() > 0.05:
		if model:
			model.rotation.y = lerp_angle(model.rotation.y, atan2(direction.x, direction.z), delta * 9.0)
		_play_first(["run", "Run", "walk", "Walk"])
	else:
		_play_first(["idle", "Idle", "stand"])
	move_and_slide()

func _play_first(candidates: Array) -> void:
	if not animation_player:
		return
	for clip in candidates:
		if animation_player.has_animation(clip):
			if anim_state != clip:
				animation_player.play(clip)
				anim_state = clip
			return
