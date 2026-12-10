from pathlib import Path
import json
root = Path(__file__).resolve().parents[1]
resources = root / "src/main/resources"
for path in resources.rglob("*.json"):
    json.loads(path.read_text(encoding="utf-8"))
    print("JSON OK:", path.relative_to(root))
assert (resources / "assets/midas/textures/item/midas_gauntlet.png").exists()
assert (resources / "assets/midas/items/midas_gauntlet.json").exists()
assert (resources / "data/midas/recipe/midas_gauntlet.json").exists()
print("Midas assets validated.")
