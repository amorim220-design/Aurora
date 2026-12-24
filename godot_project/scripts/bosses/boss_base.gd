class_name BossBase
extends CharacterBody3D

## Controlador modular de chefões monumentais (Ignisur, Vorghan e Val'Keth).
## Gerencia duas fases de combate, telegrafia de golpes pesados e ondas de choque em área.

enum BossId {
	IGNISUR,
	VORGHAN,
	VALKETH
}

signal boss_engaged(boss_name: String, boss_title: String, max_hp: float)
signal boss_hp_changed(current_hp: float, max_hp: float, phase: int)
signal boss_slam_triggered(origin: Vector3, radius: float)
signal boss_defeated(boss_id: BossId)

@export var boss_id: BossId = BossId.VORGHAN
@export var boss_name: String = "VORGHAN"
@export var boss_title: String = "O Colosso de Pedra"
@export var max_hp: float = 520.0
@export var move_speed: float = 2.0
@export var slam_damage: float = 26.0
@export var shockwave_radius: float = 18.0
@export var arena_radius: float = 16.0

var current_hp: float = 520.0
var arena_center: Vector3 = Vector3.ZERO
var target_player: Node3D = null
var engaged: bool = false
var is_winding_up: bool = false
var windup_timer: float = 0.0
var attack_timer: float = 2.0
var current_phase: int = 1
var is_dead: bool = false

func _ready() -> void:
	current_hp = max_hp
	arena_center = global_position
	add_to_group("bosses")

func _physics_process(delta: float) -> void:
	if is_dead:
		return
	if not target_player:
		target_player = get_tree().get_first_node_in_group("player")
	if not target_player:
		return

	var to_player: Vector3 = target_player.global_position - global_position
	to_player.y = 0.0
	var dist: float = to_player.length()

	if dist < 24.0:
		if not engaged:
			engaged = true
			boss_engaged.emit(boss_name, boss_title, max_hp)

		var dir: Vector3 = to_player.normalized()
		rotation.y = lerp_angle(rotation.y, atan2(-dir.x, -dir.z), 4.0 * delta)

		if not is_winding_up and dist > 5.0:
			var speed = move_speed * (1.35 if current_phase == 2 else 1.0)
			var next_pos = global_position + dir * speed * delta
			if next_pos.distance_to(arena_center) < arena_radius:
				velocity.x = dir.x * speed
				velocity.z = dir.z * speed
			else:
				velocity.x = 0.0
				velocity.z = 0.0
		else:
			velocity.x = 0.0
			velocity.z = 0.0

		if is_winding_up:
			windup_timer -= delta
			if windup_timer <= 0.0:
				is_winding_up = false
				_execute_signature_attack()
		else:
			attack_timer -= delta
			if attack_timer <= 0.0:
				is_winding_up = true
				windup_timer = 0.7 if current_phase == 2 else 0.95
				attack_timer = 2.3 if current_phase == 2 else 3.2

	move_and_slide()

func _execute_signature_attack() -> void:
	boss_slam_triggered.emit(global_position, shockwave_radius)
	if target_player and global_position.distance_to(target_player.global_position) <= shockwave_radius * 0.55:
		if target_player.has_node("CharacterStats"):
			target_player.get_node("CharacterStats").take_damage(slam_damage)

func take_damage(amount: float) -> void:
	if is_dead:
		return
	current_hp = maxf(0.0, current_hp - amount)
	if current_hp <= max_hp * 0.5 and current_phase == 1:
		current_phase = 2
	boss_hp_changed.emit(current_hp, max_hp, current_phase)

	if current_hp <= 0.0:
		is_dead = true
		boss_defeated.emit(boss_id)
		queue_free()
