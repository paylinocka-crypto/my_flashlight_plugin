import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:my_flashlight_plugin_example/main.dart';

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('the example opens on a device', (tester) async {
    await tester.pumpWidget(const FlashlightExample());
    expect(find.text('Перемкнути ліхтарик'), findsOneWidget);
  });
}
