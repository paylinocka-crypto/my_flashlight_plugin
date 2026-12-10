import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

/// Outcome of a single request. Success reflects the native confirmation.
enum FlashlightResult {
  enabled,
  disabled,
  unsupported,
  noFlash,
  permissionDenied,
  cameraBusy,
  inactive,
  busy,
  timeout,
  unavailable,
  failed;

  static FlashlightResult _fromCode(String? code) => switch (code) {
    'enabled' => enabled,
    'disabled' => disabled,
    'unsupported' => unsupported,
    'no_flash' => noFlash,
    'permission_denied' => permissionDenied,
    'camera_busy' => cameraBusy,
    'inactive' => inactive,
    'busy' => busy,
    'timeout' => timeout,
    'unavailable' => unavailable,
    _ => failed,
  };
}

abstract final class MyFlashlightPlugin {
  static const _channel = MethodChannel('ua.smartfit/flashlight');

  /// Toggles the Android torch while the host activity is in the foreground.
  static Future<FlashlightResult> toggle() async {
    if (kIsWeb || defaultTargetPlatform != TargetPlatform.android) {
      return FlashlightResult.unsupported;
    }
    try {
      return FlashlightResult._fromCode(await _channel.invokeMethod('toggle'));
    } on MissingPluginException {
      return FlashlightResult.unavailable;
    } on PlatformException catch (error) {
      final outcome = FlashlightResult._fromCode(error.code);
      return switch (outcome) {
        FlashlightResult.enabled ||
        FlashlightResult.disabled => FlashlightResult.failed,
        _ => outcome,
      };
    } on TypeError {
      return FlashlightResult.failed;
    }
  }
}
