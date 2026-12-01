#!/bin/sh
# Build and run ShelfWise (Linux / macOS / Git Bash)
#   ./run.sh        -> start the app
#   ./run.sh test   -> run the tests
set -e
rm -rf out
javac -d out $(find src test -name "*.java")
if [ "$1" = "test" ]; then
    java -cp out com.shelfwise.LibraryTest
else
    java -cp out com.shelfwise.ui.ConsoleApp
fi
