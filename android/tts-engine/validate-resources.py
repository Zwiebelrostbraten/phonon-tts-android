#!/usr/bin/env python3
"""Focused static release checks: locale parity and authoritative pinned CPU catalog."""
from pathlib import Path
import json
import re
import xml.etree.ElementTree as ET

app = Path(__file__).resolve().parent
res = app / 'src/main/res'
locales = ['en', 'de', 'fr', 'es', 'pt']
sets = {}
for lang in locales:
    path = res / ('values' if lang == 'en' else f'values-{lang}') / 'strings.xml'
    elements = ET.parse(path).getroot().findall('string') + ET.parse(path.with_name('pronunciation.xml')).getroot().findall('string')
    strings = {e.attrib['name']: ''.join(e.itertext()) for e in elements}
    assert len(strings) == len(elements), f'Duplicate key in {lang}'
    sets[lang] = strings
base = sets['en']
assert all(strings['about_fork'].startswith('1.4.1 · ') for strings in sets.values())
assert len(base) >= 96 and 'prefer_language' not in base
pattern = r'%(?:\d+\$)?[\d.]*[a-zA-Z%]'
for lang, strings in sets.items():
    assert strings.keys() == base.keys(), f'Key mismatch: {lang}'
    for key, text in strings.items():
        assert sorted(re.findall(pattern, text)) == sorted(re.findall(pattern, base[key])), (lang, key)
        assert text.strip(), (lang, key, 'empty translation')
assert sorted(p.name for p in res.glob('values-*/strings.xml')) == ['strings.xml'] * 4
config = ET.parse(res / 'xml/locales_config.xml').getroot()
assert [e.attrib['{http://schemas.android.com/apk/res/android}name'] for e in config] == locales
source = (app / 'src/main/java/ai/gradium/phonon/tts/ModelCatalog.kt').read_text()
pins = json.loads((app / 'src/test/resources/catalog-pins.json').read_text())
assert source.count('        DownloadModel(') == len(pins) == 17
for model in pins:
    assert f'"{model["id"]}"' in source
    assert f'"gradium/{model["id"]}"' in source
    assert f'"{model["sha"]}"' in source
    for f in model['files']:
        extra = ', true' if f.get('lfsPointer') else ''
        line = f'ModelFile("{f["name"]}", {f["size"]}, "{f["hash"]}", {str(f["gitBlob"]).lower()}{extra})'
        assert line in source, (model['id'], f['name'])
print(f'PASS: {len(base)} strings × 5 locales; format parity; localeConfig; 17 pinned Q8 catalogs with exact sizes and hashes')

# All public assets are pinned, hash-verified, unique, and represented exactly once.
import hashlib
from collections import Counter
assets = app / 'src/main/assets'
manifest = json.loads((assets / 'voices-manifest.json').read_text())
voices = manifest['voices']
assert manifest['revision'] == '6eb682034a8b7ddf8b0cc14664975b93f1bcb403'
assert Counter(v['language'] for v in voices) == dict(en=42, es=25, de=13, fr=15, pt=12, it=6, ar=6, hi=6, sv=6, ko=6, pl=6, nl=6, fi=5, no=5, ja=6)
assert len({v['name'] for v in voices}) == len({v['asset'] for v in voices}) == 165
assert sum(v['bytes'] for v in voices) == 42262440
for voice in voices:
    assert re.fullmatch(r'voices/[A-Za-z0-9_-]+\.safetensors', voice['filename'])
    assert re.fullmatch(r'[a-f0-9]{64}', voice['sha256'])
legacy = json.loads((assets / 'german-voices/manifest.json').read_text())
for voice in legacy['voices']:
    current = next(v for v in voices if v['name'] == voice['name'])
    assert current['sha256'] == voice['sha256'] and current['bytes'] == voice['bytes']
assert not list(assets.rglob('*.safetensors'))
ui = (app / 'src/main/java/ai/gradium/phonon/tts/SettingsScreen.kt').read_text()
assert ui.count('ModelChoiceRow(') == 3  # two callers, one shared implementation
row = ui[ui.index('private fun ModelChoiceRow'):]
assert 'verticalAlignment = Alignment.CenterVertically' in row
assert 'Alignment.Top' not in row and 'onClick = null' in row
assert ui.count('.selectableGroup()') == 2
home, sheets = ui.split('if (modelSheet == ModelSheet.Source)', 1)
assert home.index('add_model_button') < home.index('state.installed.forEach')
assert 'empty_add_model_button' in home and 'model_settings_button' in home
for tag in ('choose_download_button', 'import_model_button', 'automatic_selection_switch'):
    assert tag not in home and tag in sheets, tag
assert 'R.string.import_help' not in home
assert 'modelSheet = ModelSheet.Catalog' in sheets and 'actions.importModel()' in sheets
assert ui.index('open_failed_model_button') < ui.index('state.installed.forEach')
assert 'automatic_selection_switch' in ui and 'language_default_' in ui
# Each labeled row owns the single switch action, including its text.
for tag, label in [('follow_system_prosody', 'system_prosody'),
                   ('automatic_selection_switch', 'automatic_selection'),
                   ('auto_detect_switch', 'auto_detect')]:
    start = ui.index(f'.testTag("{tag}")')
    row = ui[ui.rindex('Row(', 0, start):start]
    assert '.toggleable(' in row and 'role = Role.Switch' in row, tag
    contents = ui[start:ui.index('Switch(', start)]
    assert f'R.string.{label})' in contents, tag
    child = ui[ui.index('Switch(', start):].split(')', 1)[0]
    assert 'onCheckedChange = null' in child and 'clearAndSetSemantics' in child, tag
assert 'model_search_input' in ui and 'Routing.matchLanguage' in ui
print('PASS: 165 pinned public voice metadata entries, no embedding assets, 15 language counts, original German identities; shared centered model row')

model_src = (app / 'src/main/java/ai/gradium/phonon/tts/Model.kt').read_text()
install = model_src[model_src.index('fun install(context:'):model_src.index('fun code(language:')]
assert 'verifyCheckpointOffline' not in install, 'Never replace a model without native validation'
assert 'activate(context,' in install
assert 'VoicePacks.download' not in ui
activity = (app / 'src/main/java/ai/gradium/phonon/tts/SettingsActivity.kt').read_text()
assert activity.count('VoicePacks.download(') == 1
assert activity.index('downloadPack = {') < activity.index('VoicePacks.download(') < activity.index('selectInstalled = {')
assert 'shownVoiceGeneration != VoicePacks.generation' in activity
assert 'preview?.shutdown()' in activity
service = (app / 'src/main/java/ai/gradium/phonon/tts/InstallService.kt').read_text()
assert service.index('Model.install(') < service.index('AutoVoices.fetch(') < service.index('VoicePacks.download(')
assert 'model.languages' in service
print('PASS: voices follow model installation; manual retry and preview refresh available')