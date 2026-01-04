import os
import json

base_path = "src/main/resources/data/minecraft/recipe"
os.makedirs(base_path, exist_ok=True)

recipes = [
    # Iron
    {"name": "iron_ingots_from_block_smelting", "type": "minecraft:smelting", "input": "minecraft:iron_block", "output": "minecraft:iron_ingot", "count": 9, "time": 300, "xp": 1.0},
    {"name": "iron_ingots_from_block_blasting", "type": "minecraft:blasting", "input": "minecraft:iron_block", "output": "minecraft:iron_ingot", "count": 9, "time": 150, "xp": 1.0},
    # Gold
    {"name": "gold_ingots_from_block_smelting", "type": "minecraft:smelting", "input": "minecraft:gold_block", "output": "minecraft:gold_ingot", "count": 9, "time": 300, "xp": 1.0},
    {"name": "gold_ingots_from_block_blasting", "type": "minecraft:blasting", "input": "minecraft:gold_block", "output": "minecraft:gold_ingot", "count": 9, "time": 150, "xp": 1.0},
    # Copper
    {"name": "copper_ingots_from_block_smelting", "type": "minecraft:smelting", "input": "minecraft:copper_block", "output": "minecraft:copper_ingot", "count": 9, "time": 300, "xp": 1.0},
    {"name": "copper_ingots_from_block_blasting", "type": "minecraft:blasting", "input": "minecraft:copper_block", "output": "minecraft:copper_ingot", "count": 9, "time": 150, "xp": 1.0},
]

for r in recipes:
    data = {
        "type": r["type"],
        "cookingtime": r["time"],
        "experience": r["xp"],
        "ingredient": {
            "item": r["input"]
        },
        "result": {
            "id": r["output"],
            "count": r["count"]
        }
    }
    
    with open(f"{base_path}/{r['name']}.json", "w") as f:
        json.dump(data, f, indent=2)

print("Done")

