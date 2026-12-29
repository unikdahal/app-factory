"""Develops rooms again from their negatives, without following the light once more: python3 again.py corridor:night dorm:dusk ..."""
import sys
WHATS = sys.argv[1:]
sys.argv = ['rooms.py', 'none', '64', '1']
import rooms
for w in WHATS: rooms.develop(*w.split(':'))
