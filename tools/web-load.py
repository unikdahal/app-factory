"""Style the stock Web exporter download meter without replacing its loader."""
from pathlib import Path
import sys

page = Path(sys.argv[1])
data = page.read_text()
assert 'id="status-progress"' in data
style = """
#status{visibility:visible;background:radial-gradient(ellipse at 50% 42%,#25425a 0%,#0d1930 67%);color:#ffedbd}
#status::before{content:"";display:block;background:url("index.icon.png") center/cover;width:min(40vw,22vh);aspect-ratio:1;border-radius:24%;box-shadow:0 0 0 2px #ffcf77,0 12px 34px #030c1c99}
#status::after{content:"Room to Rich";font:bold clamp(22px,7vw,36px)/1.2 system-ui,sans-serif;margin-top:5vh}
#status-progress{width:52%;bottom:23%;height:8px;appearance:none;border:1px solid #bb8d54;border-radius:8px;background:#091123;overflow:hidden;accent-color:#ffbe4f}
#status-progress::-webkit-progress-bar{background:#091123}
#status-progress::-webkit-progress-value{background:#ffbe4f}
#status-progress::-moz-progress-bar{background:#ffbe4f}
#status-notice{position:absolute;background:#29172a;color:#fff1ce}
"""
data = data.replace("</style>", style + "</style>").replace('id="status-progress"', 'id="status-progress" aria-label="Loading the game"')
# Keep a synchronous fallback where a quick reload can always find it.
storage = """
<script>
window.roomStorage = {
  read() {
    try {return localStorage.getItem('room-to-rich.family.v1') || ''} catch {return ''}
  },
  write(record) {
    try {localStorage.setItem('room-to-rich.family.v1', record)} catch {}
  }
}
</script>
"""
page.write_text(data.replace("</head>",storage+"</head>"))
