"""Draw from visible settings. Reuse pending draw on retries."""
import json, random, re
from pathlib import Path
root=Path(__file__).resolve().parents[1]
file=root/'tests/option-checks.json'
screen=next((root/'src/main/java').rglob('NeoFavoriteItemsConfigScreen.java')).read_text('utf8')
actions=sorted(set(re.findall(r'Policy[.]Action[.]([A-Z]+)',screen.split('void protections()')[1].split('private void action(')[0])))
actions=sorted(set(actions)
    | set(re.findall(r'addHelpRow[(]"([^"]+)"',screen))
    | {"server."+a for a in re.findall(r'addServer(?:Row|Toggle)[(]"([^"]+)"',screen)}
    | set(re.findall(r'choice[(]"([^"]+)"',screen))
    | set(re.findall(r'addRow[(]configPanel,"([^"]+)",toggle[(]',screen)))
state=json.loads(file.read_text('utf8')) if file.exists() else dict(passed=[],pending=[],history=[])
if set(state['pending']) & set(state['passed']) or len(set(state['pending']))!=len(state['pending']):
    raise ValueError("invalid pending sample")
if not state['pending']:
    remaining=sorted(set(actions)-set(state['passed'])-set(state.get('recheck',[])))
    state['pending']=random.SystemRandom().sample(remaining,min(10,len(remaining)))
    file.write_text(json.dumps(state,indent=2)+'\n','utf8')
print(len(actions),len(state["passed"]),state["pending"])
