class_name EnemyBase
extends CharacterBody3D

## IA modular para os 6 arquétipos de inimigos de Projeto Aurora.
## Suporta patrulha, perseguição, recuo de magos à distância e feedback de dano.

enum Archetype {
	ASH_WARRIOR,
	SHADOW_MAGE,
	RUNIC_LURKER,
	MAGMA_HOUND,
	FROST_GOLEM,
	VOID_HORROR
}

signal enemy_damaged(current_hp: float, max_hp: float)
signal enemy_defeated(enemy_node: EnemyBase, position: Vector3)

@export var archetype: Archetype = Archetype.ASH_WARRIOR
@export var max_hp: float = 65.0
@export var move_speed: float = 3.4
@export var attack_damage: float = 12.0
@export var attack_range: float = 2.2
@export var detection_radius: float = 18.0
@export var is_ranged: bool = false
@export var attack_cooldown_time: float = 1.8
@export var projectile_scene: PackedScene

var current_hp: float = 65.0
var home_position: Vector3 = Vector3.ZERO
var target_player: Node3D = null
var cooldown_timer: float = 0.0
var is_dead: bool = false

func _ready() -> void:
	current_hp = max_hp
	home_position = global_position
	add_to_group("enemies")

func _physics_process(delta: float) -> void:
	if is_dead:
		return
	if not is_on_floor():
		velocity.y -= 20.0 * delta
	if cooldown_timer > 0.0:
		cooldown_timer -= delta

	if not target_player:
		target_player = get_tree().get_first_node_in_group("player")
	if not target_player:
		return

	var to_player: Vector3 = target_player.global_position - global_position
	to_player.y = 0.0
	var dist: float = to_player.length()

	if dist <= detection_radius:
		var dir: Vector3 = to_player.normalized()
		rotation.y = lerp_angle(rotation.y, atan2(-dir.x, -dir.z), 10.0 * delta)
		if is_ranged:
			_process_ranged_ai(dir, dist)
		else:
			_process_melee_ai(dir, dist)
	else:
		var to_home: Vector3 = home_position - global_position
		to_home.y = 0.0
		if to_home.length() > 1.2:
			var hdir = to_home.normalized()
			velocity.x = hdir.x * (move_speed * 0.5)
			velocity.z = hdir.z * (move_speed * 0.5)
		else:
			velocity.x = move_toward(velocity.x, 0.0, 8.0 * delta)
			velocity.z = move_toward(velocity.z, 0.0, 8.0 * delta)

	move_and_slide()

func _process_melee_ai(dir: Vector3, dist: float) -> void:
	if dist > attack_range:
		velocity.x = dir.x * move_speed
		velocity.z = dir.z * move_speed
	else:
		velocity.x = 0.0
		velocity.z = 0.0
		if cooldown_timer <= 0.0:
			cooldown_timer = attack_cooldown_time
			if target_player.has_node("CharacterStats"):
				target_player.get_node("CharacterStats").take_damage(attack_damage)

func _process_ranged_ai(dir: Vector3, dist: float) -> void:
	if dist > attack_range:
		velocity.x = dir.x * move_speed
		velocity.z = dir.z * move_speed
	elif dist < 5.5:
		velocity.x = -dir.x * (move_speed * 0.6)
		velocity.z = -dir.z * (move_speed * 0.6)
	else:
		velocity.x = 0.0
		velocity.z = 0.0

	if dist <= attack_range + 1.5 and cooldown_timer <= 0.0:
		cooldown_timer = attack_cooldown_time
		_fire_projectile(dir)

func _fire_projectile(dir: Vector3) -> void:
	if projectile_scene:
		var proj = projectile_scene.instantiate()
		get_tree().current_scene.add_child(proj)
		if proj is Node3D:
			proj.global_position = global_position + Vector3(0, 1.2, 0) + dir * 0.8

func take_damage(amount: float) -> void:
	if is_dead:
		return
	current_hp = maxf(0.0, current_hp - amount)
	enemy_damaged.emit(current_hp, max_hp)
	if current_hp <= 0.0:
		is_dead = true
		enemy_defeated.emit(self, global_position)
		queue_free()
