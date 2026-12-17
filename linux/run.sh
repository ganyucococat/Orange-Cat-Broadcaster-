#!/bin/bash
cd "$(dirname "$0")"
export PYTHONPATH="$PWD/pylibs${PYTHONPATH:+:$PYTHONPATH}"
export QT_QPA_PLATFORM="${QT_QPA_PLATFORM:-xcb}"
exec python3 src/app.py "$@"
