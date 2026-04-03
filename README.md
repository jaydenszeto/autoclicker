# AutoClicker

Cross-platform autoclicker with configurable CPS and natural click randomization. Works on macOS and Windows.

## Controls

| Key | Action |
|-----|--------|
| F6 | Arm / disarm |
| F7 | Hide / show overlay |
| Hold Q | Left click |
| Hold E | Right click |

## Requirements

- Java 17+
- macOS: grant Accessibility permissions in System Settings > Privacy & Security > Accessibility
- Windows: run as Administrator if hotkeys don't work

## Build & Run

```bash
./gradlew shadowJar
java -jar build/libs/autoclicker.jar
```
