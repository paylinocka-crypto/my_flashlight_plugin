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

  test('requests toggle and reads enabled then disabled from native', () async {
    var calls = 0;
    messenger.setMockMethodCallHandler(channel, (call) async {
      expect(call.method, 'toggle');
      expect(call.arguments, isNull);
      return calls++ == 0 ? 'enabled' : 'disabled';
    });
    expect(await MyFlashlightPlugin.toggle(), FlashlightResult.enabled);
    expect(await MyFlashlightPlugin.toggle(), FlashlightResult.disabled);
    expect(calls, 2);
  });

  for (final platform in TargetPlatform.values) {
    if (platform == TargetPlatform.android) continue;
    test('${platform.name} falls back without sending a message', () async {
      debugDefaultTargetPlatformOverride = platform;
      messenger.setMockMethodCallHandler(channel, (_) async {
        fail('Unsupported platform must not invoke the Android channel');
      });
      expect(await MyFlashlightPlugin.toggle(), FlashlightResult.unsupported);
    });
  }

  test('missing Android implementation is a controlled result', () async {
    expect(await MyFlashlightPlugin.toggle(), FlashlightResult.unavailable);
  });

  test('malformed channel replies cannot be interpreted as success', () async {
    messenger.setMockMethodCallHandler(channel, (_) async => true);
    expect(await MyFlashlightPlugin.toggle(), FlashlightResult.failed);
    messenger.setMockMethodCallHandler(channel, (_) async => 'unknown');
    expect(await MyFlashlightPlugin.toggle(), FlashlightResult.failed);
  });
}
