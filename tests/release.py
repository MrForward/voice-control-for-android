"""Exercise the actual signed upgrade in a disposable Android 10 emulator."""
import pathlib, re, subprocess, time, xml.etree.ElementTree as ET

package = 'io.github.mrforward.voicecontrol'
screens = pathlib.Path('build/screens')
screens.mkdir(parents=True, exist_ok=True)

def adb(*cmd):
    return subprocess.check_output(['adb', *cmd])

def shell(*cmd):
    return adb('shell', *cmd).decode().strip()

def screenshot(name):
    (screens / (name + '.png')).write_bytes(adb('exec-out', 'screencap', '-p'))

def find(*names):
    for _ in range(3):
        time.sleep(0.7)
        shell('uiautomator', 'dump', '/sdcard/window.xml')
        xml = adb('exec-out', 'cat', '/sdcard/window.xml')
        (screens / 'window.xml').write_bytes(xml)
        nodes = list(ET.fromstring(xml).iter('node'))
        texts = [node.get('text', '') for node in nodes]
        for name in names:
            for node, text in zip(nodes, texts):
                if (name == '@input' and node.get('class') == 'android.widget.EditText') or (
                        name.startswith('~') and name[1:].lower() in text.lower()) or text.lower() == name.lower():
                    print('Found', name, flush=True)
                    return node
        print('Waiting for', names, texts, flush=True)
    raise AssertionError(names)

def tap(*names):
    node = find(*names)
    x,y,r,b = map(int, re.findall(r'\d+', node.get('bounds')))
    shell('input', 'tap', str((x+r)//2), str((y+b)//2))
    time.sleep(0.6)

def start():
    shell('am', 'force-stop', package)
    print(shell('am','start','-W','-n',package+'/dev.voiceflow.local.MainActivity'))
    time.sleep(1)

def install(path):
    output = adb('install','-r',path).decode()
    assert 'Success' in output, output

def test():
    assert shell('getprop','ro.kernel.qemu') == '1', 'Use an emulator'
    shell('settings','put','secure','show_ime_with_hard_keyboard','0')
    shell('wm','size','1080x2400')
    shell('wm','density','340')
    for pkg in shell('pm','list','packages').splitlines():
        if 'camera' in pkg.lower() and pkg.startswith('package:com.android.camera'):
            print(shell('pm','disable-user','--user','0',pkg.split(':')[1]))
    install('tests/camera/build/camera.apk')
    install('build/old.apk')
    start()
    tap('@input')
    shell('input','text','draft%sa%spost%sabout%spicnic')
    tap('Run')
    find('~A moment from picnic')
    tap('Save routine')
    tap('@input')
    shell('input','text','legacy')
    tap('Save')
    find('~Saved legacy')
    install('build/new.apk')
    start()
    tap('legacy')
    tap('Use caption only')
    find('~A moment from picnic')
    screenshot('upgrade')
    tap('Speak')
    tap('Speak')
    find('~Check the words')
    tap('Run')
    find('~A moment from devfest')
    find('Choose app')
    screenshot('review')
    tap('Cancel')
    find('~Black & white applied')
    tap('Save routine')
    tap('@input')
    shell('input','text','party')
    tap('Save')
    find('~Saved party')
    start()
    tap('party')
    tap('Take selfie')
    find('~Black & white applied')
    find('~A moment from devfest')
    screenshot('replay')
    tap('Review draft')
    tap('Choose app')
    tap('Verify Photo','Test Camera','~Verify Photo')
    find('Received photo and caption')
    screenshot('received')
    start()
    tap('party')
    tap('Delete')
    tap('Delete')
    find('Routine deleted.')
    print('PASS signed upgrade, replay, speech result, capture, review, cancel, share bytes, delete')

try:
    test()
finally:
    screenshot('last')
    (screens / 'crashes.txt').write_bytes(adb('logcat','-d','-b','crash'))
