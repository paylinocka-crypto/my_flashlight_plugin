import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const channel = MethodChannel('ua.smartfit/flashlight');
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;

  setUp(() => debugDefaultTargetPlatformOverride = TargetPlatform.android);
  tearDown(() {
    messenger.setMockMethodCallHandler(channel, null);
    debugDefaultTargetPlatformOverride = null;
  });

  const outcomes = {
    'no_flash': FlashlightResult.noFlash,
    'camera_busy': FlashlightResult.cameraBusy,
    'permission_denied': FlashlightResult.permissionDenied,
    'inactive': FlashlightResult.inactive,
    'busy': FlashlightResult.busy,
    'timeout': FlashlightResult.timeout,
    'unavailable': FlashlightResult.unavailable,
  };
  for (final entry in outcomes.entries) {
    test('maps the native ${entry.key} response', () async {
      messenger.setMockMethodCallHandler(channel, (_) async => entry.key);
      expect(await MyFlashlightPlugin.toggle(), entry.value);
    });
  }

  test('platform errors are controlled and distinguish permission', () async {
    messenger.setMockMethodCallHandler(channel, (_) async {
      throw PlatformException(code: 'permission_denied');
    });
    expect(
      await MyFlashlightPlugin.toggle(),
      FlashlightResult.permissionDenied,
    );
    messenger.setMockMethodCallHandler(channel, (_) async {
      throw PlatformException(code: 'enabled');
    });
    expect(await MyFlashlightPlugin.toggle(), FlashlightResult.failed);
  });
}
