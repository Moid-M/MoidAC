#!/bin/bash
JAVA_HOME="$HOME/.local/share/PrismLauncher/java/java-runtime-epsilon"
cd test_server
cp ../build/libs/MoidAC-1.0.1.jar plugins/
exec "$JAVA_HOME/bin/java" -Xmx1G -jar server.jar --nogui
