class_name LoreManager
extends Node

## Gerenciador de Histórias, Crônicas de Capítulos e Monólitos de Exploração de Projeto Aurora.

signal story_banner_requested(speaker: String, title: String, text: String)
signal lore_discovered(lore_id: String, total_found: int, total_entries: int)

var discovered_ids: Array[String] = []

const LORE_CHRONICLES := {
	"lore_01_rupture": {
		"title": "I. A Noite da Ruptura",
		"author": "Arquivista Soren",
		"text": "Quando os sete arcanistas tentaram aprisionar o Coração de Aurora em pedra viva, o céu rasgou-se em relâmpagos ciano."
	},
	"lore_02_oath_blade": {
		"title": "II. O Juramento da Lâmina Rúnica",
		"author": "Ordem dos Despertos",
		"text": "Apenas um Desperto pode empunhar aço gravado em safira estelar sem ser consumido."
	},
	"lore_03_ash_pact": {
		"title": "III. O Pacto das Cinzas",
		"author": "General Kaelen",
		"text": "Ignisur prometeu que o fogo substituiria a luz perdida de Aurora, mas suas asas viraram brasas eternas."
	},
	"lore_04_forging_vorghan": {
		"title": "IV. A Forja de Vorghan",
		"author": "Mestre Escultor Thrain",
		"text": "Vorghan foi esculpido da espinha da montanha com um fragmento vivo de Aurora pulsando em seu peito."
	},
	"lore_05_star_bridge": {
		"title": "V. Os Degraus do Firmamento",
		"author": "Sacerdotisa Lyra",
		"text": "Os cristais cantam sobre mármore e obsidiana para aquele que derrotar o Colosso."
	},
	"lore_06_valketh_fall": {
		"title": "VI. A Queda de Val'Keth",
		"author": "Inscrição do Trono Partido",
		"text": "Para proteger o Coração, Val'Keth absorveu a maré abissal em sua estátua de mármore e ouro."
	}
}

func unlock_lore(lore_id: String) -> void:
	if lore_id in discovered_ids or not LORE_CHRONICLES.has(lore_id):
		return
	discovered_ids.append(lore_id)
	var entry = LORE_CHRONICLES[lore_id]
	lore_discovered.emit(lore_id, discovered_ids.size(), LORE_CHRONICLES.size())
	story_banner_requested.emit(entry["author"], entry["title"], entry["text"])
