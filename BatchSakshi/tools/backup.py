"""Package this exact offline release for local restore, plus an optional failure exercise."""
from pathlib import Path
import sys,zipfile
src=Path(__file__).resolve().parents[1]/'app/src/main/assets/archive'
folder=Path(sys.argv[1]) if len(sys.argv)>1 else src.parents[3]/'build'/'backups'
folder.mkdir(parents=True,exist_ok=True)
for damaged,name in [(False,'NovYX-archive-v1.zip'),(True,'TEST-reject-damaged-archive.zip')]:
    with zipfile.ZipFile(folder/name,'w',zipfile.ZIP_DEFLATED) as z:
        for f in sorted(src.iterdir()):
            if damaged and f.name=='ledger.sqlite':z.writestr(f.name,b'damaged training fixture')
            else:z.write(f,f.name)
    print(folder/name)
