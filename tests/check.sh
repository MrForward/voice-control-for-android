#!/usr/bin/env bash
set -eu
src=app/src/main/java/dev/voiceflow/local
javac -d build/tests "$src/Command.java" "$src/PhotoPlan.java" tests/CommandTest.java tests/PhotoPlanTest.java "$src/ScreenCommand.java" tests/ScreenCommandTest.java "$src/AiSuggestion.java" tests/AiSuggestionTest.java
java -ea -cp build/tests dev.voiceflow.local.CommandTest
java -ea -cp build/tests dev.voiceflow.local.PhotoPlanTest
java -ea -cp build/tests dev.voiceflow.local.ScreenCommandTest
java -ea -cp build/tests dev.voiceflow.local.AiSuggestionTest
