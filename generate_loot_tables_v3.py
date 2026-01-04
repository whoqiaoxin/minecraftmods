import os
import json

# Correct path assuming running from project root
base_path = "src/main/resources/data/minecraft/loot_tables/blocks"

blocks = {
    "iron_block": "iron_ingot",
    "gold_block": "gold_ingot",
    "copper_block": "copper_ingot",
    "exposed_copper": "copper_ingot",
    "weathered_copper": "copper_ingot",
    "oxidized_copper": "copper_ingot",
    "waxed_copper_block": "copper_ingot",
    "waxed_exposed_copper": "copper_ingot",
    "waxed_weathered_copper": "copper_ingot",
    "waxed_oxidized_copper": "copper_ingot"
}

os.makedirs(base_path, exist_ok=True)

for block, ingot in blocks.items():
    data = {
        "type": "minecraft:block",
        "pools": [
            {
                "rolls": 1,
                "entries": [
                    {
                        "type": "minecraft:alternatives",
                        "children": [
                            {
                                "type": "minecraft:item",
                                "name": "minecraft:" + block,
                                "conditions": [
                                    {
                                        "condition": "minecraft:match_tool",
                                        "predicate": {
                                            "sub_predicates": {
                                                "minecraft:enchantments": [
                                                    {
                                                        "enchantment": "minecraft:silk_touch",
                                                        "levels": {
                                                            "min": 1
                                                        }
                                                    }
                                                ]
                                            }
                                        }
                                    }
                                ]
                            },
                            {
                                "type": "minecraft:item",
                                "name": "minecraft:" + ingot,
                                "functions": [
                                    {
                                        "function": "minecraft:set_count",
                                        "count": 9
                                    }
                                ]
                            }
                        ]
                    }
                ]
            }
        ]
    }
    
    with open(f"{base_path}/{block}.json", "w") as f:
        json.dump(data, f, indent=2)

print("Done")

