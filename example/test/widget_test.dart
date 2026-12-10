import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:my_flashlight_plugin_example/main.dart';

void main() {
  testWidgets('example displays the native outcome', (tester) async {
    const channel = MethodChannel('ua.smartfit/flashlight');
    final messenger = tester.binding.defaultBinaryMessenger;
    messenger.setMockMethodCallHandler(channel, (_) async => 'no_flash');
    addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
    await tester.pumpWidget(const FlashlightExample());
    await tester.tap(find.text('Перемкнути ліхтарик'));
    await tester.pumpAndSettle();
    expect(find.text('noFlash'), findsOneWidget);
  });
}
