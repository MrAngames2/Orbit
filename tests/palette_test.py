"""Check the plugin's pure color functions without loading Android modules."""
import ast
from pathlib import Path

source = ast.parse(Path("assets/Orbit.plugin").read_text())
source.body = [node for node in source.body if isinstance(node, (ast.Import, ast.FunctionDef))]
namespace = {}
exec(compile(source, "Orbit.plugin", "exec"), namespace)
for tone in ("becaff", "bdf7ed", "dddddd", "f7bdd8"):
    lines = ["bubble=a1_200", "fade=a1_200(a=50)", "fixed=-1", "skip=unknown"]
    colors = dict(item.split("=") for item in namespace["render"](lines, tone))
    assert int(colors["bubble"]) & 0xffffff == int(tone, 16)
    assert int(colors["fade"]) >> 24 == -128
    assert colors["fixed"] == "-1" and "skip" not in colors
