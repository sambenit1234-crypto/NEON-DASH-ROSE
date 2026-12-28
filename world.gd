extends Node3D

var player: CharacterBody3D
var hud: Label
var artifact: Area3D
var collected := false

func _ready() -> void:
	_setup_input()
	_make_environment()
	_make_jungle()
	_make_ruins()
	_make_player()
	_make_guards()
	_make_artifact()
	_make_hud()

func _setup_input() -> void:
	var mapping = {
		"forward":[KEY_W,KEY_UP], "back":[KEY_S,KEY_DOWN],
		"left":[KEY_A,KEY_LEFT], "right":[KEY_D,KEY_RIGHT],
		"jump":[KEY_SPACE], "sprint":[KEY_SHIFT]
	}
	for action in mapping:
		if not InputMap.has_action(action):
			InputMap.add_action(action)
		for key in mapping[action]:
			var e := InputEventKey.new()
			e.keycode = key
			InputMap.action_add_event(action,e)

func material(c: Color, roughness := 0.85) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = c
	m.roughness = roughness
	return m

func mesh_box(parent: Node3D, size: Vector3, pos: Vector3, mat: Material) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	var m := BoxMesh.new()
	m.size = size
	n.mesh = m
	n.position = pos
	n.material_override = mat
	parent.add_child(n)
	return n

func mesh_cylinder(parent: Node3D, h: float, r: float, pos: Vector3, mat: Material) -> MeshInstance3D:
	var n := MeshInstance3D.new()
	var m := CylinderMesh.new()
	m.height = h
	m.top_radius = r
	m.bottom_radius = r
	n.mesh = m
	n.position = pos
	n.material_override = mat
	parent.add_child(n)
	return n

func _make_environment() -> void:
	var env_node := WorldEnvironment.new()
	var env := Environment.new()
	env.background_mode = Environment.BG_SKY
	env.sky = Sky.new()
	var sky_mat := ProceduralSkyMaterial.new()
	sky_mat.sky_top_color = Color(0.12,0.23,0.28)
	sky_mat.sky_horizon_color = Color(0.56,0.63,0.48)
	sky_mat.ground_bottom_color = Color(0.08,0.13,0.07)
	sky_mat.ground_horizon_color = Color(0.34,0.40,0.25)
	env.sky.sky_material = sky_mat
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color(0.42,0.50,0.37)
	env.ambient_light_energy = 0.65
	env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	env_node.environment = env
	add_child(env_node)
	var sun := DirectionalLight3D.new()
	sun.rotation_degrees = Vector3(-48,-35,0)
	sun.light_energy = 1.15
	sun.shadow_enabled = true
	add_child(sun)
	var ground := mesh_box(self,Vector3(120,1,120),Vector3(0,-0.55,0),material(Color(0.12,0.20,0.09)))
	ground.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF

func _make_jungle() -> void:
	var trunk_mat := material(Color(0.20,0.12,0.07))
	var leaf_mats := [material(Color(0.08,0.22,0.09)),material(Color(0.10,0.29,0.12)),material(Color(0.15,0.31,0.12))]
	var rng := RandomNumberGenerator.new()
	rng.randomize()
	for i in range(110):
		var x := rng.randf_range(-48,48)
		var z := rng.randf_range(-48,42)
		if abs(x)<10 and z<8 and z>-28:
			continue
		var height := rng.randf_range(5.5,10.0)
		mesh_cylinder(self,height,0.28,Vector3(x,height/2,z),trunk_mat)
		var canopy := MeshInstance3D.new()
		var sphere := SphereMesh.new()
		sphere.radius = rng.randf_range(1.7,2.7)
		sphere.height = sphere.radius*2.2
		canopy.mesh = sphere
		canopy.position = Vector3(x,height+1.1,z)
		canopy.material_override = leaf_mats[rng.randi_range(0,2)]
		canopy.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		add_child(canopy)
	for i in range(180):
		var grass := MeshInstance3D.new()
		var blade := BoxMesh.new()
		blade.size = Vector3(0.08,rng.randf_range(0.3,0.8),0.08)
		grass.mesh = blade
		grass.position = Vector3(rng.randf_range(-48,48),0.05,rng.randf_range(-48,42))
		grass.material_override = leaf_mats[rng.randi_range(0,2)]
		add_child(grass)

func _make_ruins() -> void:
	var stone := material(Color(0.38,0.37,0.31))
	var moss := material(Color(0.18,0.25,0.14))
	mesh_box(self,Vector3(18,0.7,18),Vector3(0,0.1,-23),stone)
	for x in [-8.0,8.0]:
		for z in [-30.0,-16.0]:
			mesh_box(self,Vector3(1.6,6,1.6),Vector3(x,3.1,z),stone)
	mesh_box(self,Vector3(18,1.4,2),Vector3(0,6.2,-30),stone)
	mesh_box(self,Vector3(18,1.0,2),Vector3(0,6.2,-16),stone)
	for i in range(10):
		mesh_box(self,Vector3(1.0,0.8,1.0),Vector3(randf_range(-8,8),0.7,randf_range(-31,-15)),moss)
	mesh_box(self,Vector3(7,0.25,5),Vector3(0,0.65,-23),moss)

func _make_player() -> void:
	player = CharacterBody3D.new()
	player.name = "Explorer"
	player.position = Vector3(0,0.2,5)
	player.set_script(load("res://scripts/player.gd"))
	var collider := CollisionShape3D.new()
	var shape := CapsuleShape3D.new()
	shape.radius = 0.34
	shape.height = 1.7
	collider.shape = shape
	collider.position.y = 0.85
	player.add_child(collider)
	add_child(player)

func _make_guards() -> void:
	for p in [Vector3(-5,0,-17),Vector3(5,0,-26),Vector3(2,0,-33)]:
		var guard := Node3D.new()
		guard.name = "GuardPatrol"
		guard.position = p
		add_child(guard)
		var model_scene: PackedScene = load("res://assets/jungle-explorer-rigged.glb")
		if model_scene:
			var model := model_scene.instantiate()
			model.scale = Vector3(0.92,0.92,0.92)
			guard.add_child(model)
		var timer := Timer.new()
		timer.wait_time = randf_range(2.0,4.0)
		timer.autostart = true
		timer.timeout.connect(func(): guard.rotation.y += PI)
		guard.add_child(timer)

func _make_artifact() -> void:
	artifact = Area3D.new()
	artifact.position = Vector3(0,1.0,-23)
	var visual := MeshInstance3D.new()
	var mesh := SphereMesh.new()
	mesh.radius = 0.45
	mesh.height = 0.9
	visual.mesh = mesh
	visual.material_override = material(Color(1.0,0.62,0.06),0.25)
	artifact.add_child(visual)
	var glow := OmniLight3D.new()
	glow.light_color = Color(1.0,0.66,0.12)
	glow.light_energy = 2.0
	glow.omni_range = 5.0
	artifact.add_child(glow)
	var collision := CollisionShape3D.new()
	var shape := SphereShape3D.new()
	shape.radius = 1.5
	collision.shape = shape
	artifact.add_child(collision)
	artifact.body_entered.connect(_artifact_found)
	add_child(artifact)

func _artifact_found(body: Node3D) -> void:
	if body == player and not collected:
		collected = true
		artifact.queue_free()
		hud.text = "RELIC SECURED!  Mission 01 complete."

func _make_hud() -> void:
	var layer := CanvasLayer.new()
	add_child(layer)
	hud = Label.new()
	hud.text = "NEON DASH ROSE  |  JUNGLE MYSTERY\nObjective: Find the golden relic at the temple\nWASD/Arrows move • Shift sprint • Space jump • Mouse look"
	hud.position = Vector2(24,22)
	hud.add_theme_font_size_override("font_size",22)
	hud.add_theme_color_override("font_color",Color(0.95,0.94,0.75))
	layer.add_child(hud)
