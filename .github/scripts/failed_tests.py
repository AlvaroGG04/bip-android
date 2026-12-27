"""Shows the failed unit tests as annotations of the run, so nobody has to download the reports."""
import glob
import xml.etree.ElementTree as ElementTree

for path in glob.glob("**/build/test-results/**/*.xml", recursive=True):
    for case in ElementTree.parse(path).getroot().iter("testcase"):
        for failure in case.findall("failure"):
            lines = (failure.text or "").strip().splitlines()
            causes = [line for line in lines[1:] if line.startswith("Caused by")]
            # GitHub's escape for a line break inside an annotation.
            detail = "%0A".join(lines[:3] + causes)
            print(f"::error title={case.get('classname')}::{case.get('name')}%0A{detail}")
