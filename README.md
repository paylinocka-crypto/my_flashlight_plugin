# My Flashlight Plugin

Власний Flutter-плагін для апаратного ліхтарика Android. Лабораторна робота №7 з розробки мобільних застосунків, Тимоць Пауліна Миколаївна, КБ-408.

## Підтримка

| Платформа | Результат |
|---|---|
| Android API 24+ із доступним спалахом | Підтверджене `enabled` або `disabled` |
| Android без спалаху | `noFlash` |
| iOS, Web, Windows, macOS, Linux та інші | `unsupported` без виклику Android |

`CameraManager.setTorchMode` працює без відкриття камери. Для цієї операції Android API 23+ не вимагає `CAMERA` чи runtime-запиту. Мінімальний SDK плагіна — 24. Маніфест декларує спалах як необов’язкову апаратну можливість. Помилка, пов’язана з дозволом або політикою пристрою, має окремий результат. [Android CameraManager](https://developer.android.com/reference/android/hardware/camera2/CameraManager#setTorchMode(java.lang.String,boolean))

## Підключення через Git

```yaml
dependencies:
  my_flashlight_plugin:
    git:
      url: https://github.com/paylinocka-crypto/my_flashlight_plugin.git
      ref: v1.0.0
```

```dart
import 'package:my_flashlight_plugin/my_flashlight_plugin.dart';

Future<FlashlightResult> onLongPress() => MyFlashlightPlugin.toggle();
```

## Нативний протокол

Приватний `MethodChannel` має ім’я `ua.smartfit/flashlight` та підтримує `toggle`. Kotlin перевіряє системну фічу і шукає ID зі `FLASH_INFO_AVAILABLE`. Робочий `HandlerThread` послідовно виконує запити, обробляє `TorchCallback` та тайм-аут. Перед дією потрібний первинний стан, а після дії — підтвердження цільового стану. Невідомі методи повертають `notImplemented`.

| Результат | Що він означає |
|---|---|
| `permissionDenied` | Доступ заборонено ОС або політикою пристрою |
| `cameraBusy` | Камера або ресурси спалаху зайняті |
| `busy` | Попередня команда ще очікує підтвердження |
| `inactive` | Активний екран Android недоступний |
| `timeout` | Android не підтвердив стан за 2,5 секунди |
| `unavailable` | Немає сервісу камери або Android-реєстрації плагіна |
| `failed` | Невідома помилка або некоректна відповідь |

## Життєвий цикл

На паузі або від’єднанні активності плагін завершує очікувану операцію й намагається вимкнути лише спалах, увімкнений ним. При відновленні немає команди ввімкнення. Android може віддати ресурс іншому застосунку, тому фактичний стан перед кожним перемиканням визначає нативний callback. Під час від’єднання движка плагін прибирає callback та закриває робочий потік. При примусовому завершенні процесу Flutter не гарантує наш callback. Android звільняє спалах після завершення процесу, який його ввімкнув. [Життєвий цикл CameraManager](https://developer.android.com/reference/android/hardware/camera2/CameraManager#setTorchMode(java.lang.String,boolean))

## Перевірка

```powershell
flutter pub get
dart format --output=none --set-exit-if-changed .
flutter analyze
flutter test --coverage
Set-Location example
flutter test
flutter build apk --debug
Set-Location android
.\gradlew.bat :my_flashlight_plugin:testDebugUnitTest
```

Dart-тести перевіряють протокол і fallback. Kotlin-тести підставляють керований порт і перевіряють порядок команд, lifecycle та єдину відповідь. Для оптичної перевірки потрібен смартфон із фізичним спалахом.

[SmartFit Weather](https://github.com/paylinocka-crypto/mobile-app-development-labs) · [Методичка ЛР №7](https://github.com/Berezhnyj/mobile-app-development-labs/blob/lab-07/README.md)
