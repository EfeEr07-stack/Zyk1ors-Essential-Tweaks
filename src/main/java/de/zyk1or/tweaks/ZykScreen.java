name: build
on: [push, workflow_dispatch]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'

      # Loom 1.9.2 (build.gradle) braucht Gradle 8, mit Gradle 9 bricht der Build ab
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.12.1'

      - name: Projektordner suchen
        id: projekt
        run: |
          f=$(find . -name build.gradle -not -path './.git/*' | head -n 1)
          if [ -z "$f" ]; then
            echo "::error::Keine build.gradle gefunden. ZIP vor dem Hochladen entpacken!"
            exit 1
          fi
          echo "dir=$(dirname "$f")" >> "$GITHUB_OUTPUT"

      - name: Bauen
        shell: bash
        working-directory: ${{ steps.projekt.outputs.dir }}
        run: gradle build --stacktrace 2>&1 | tee "$GITHUB_WORKSPACE/build.log"

      - name: Fehler anzeigen
        if: failure()
        run: |
          {
            echo '## Build-Fehler'
            echo '```'
            if [ -f build.log ]; then
              grep -E -A4 'error:|What went wrong|Could not ' build.log | head -n 80 || tail -n 60 build.log
            else
              echo 'Fehler schon vor dem Bauen, siehe den roten Schritt.'
            fi
            echo '```'
          } >> "$GITHUB_STEP_SUMMARY"

      - uses: actions/upload-artifact@v4
        with:
          name: Zyk1or-Essential-Tweaks
          path: ${{ steps.projekt.outputs.dir }}/build/libs/*.jar
          if-no-files-found: error
