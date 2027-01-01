"""Run from a copy. This does not overwrite a team review CSV."""
from pathlib import Path
import sys,hashlib,subprocess
h=Path(__file__).resolve().parent
for row in (h/'revised.sha256').read_text().splitlines():
    sha,filename=row.split()
    assert hashlib.sha256((h/filename).read_bytes()).hexdigest().upper()==sha,filename
for file in ['original/recheck.py','original/row_check.py','ledger.py','matching.py','failures.py','review.py','storage.py']:
    subprocess.run([sys.executable,str(h/file)],check=True,cwd=h)
