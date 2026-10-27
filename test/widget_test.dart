import 'package:flutter_test/flutter_test.dart';
import 'package:dynamic_island/main.dart';
import 'package:dynamic_island/models/island_settings.dart';

void main() {
  testWidgets('Dynamic Island app smoke test', (WidgetTester tester) async {
    await tester.pumpWidget(DynamicIslandApp(
      initialSettings: IslandSettings(),
      hasOverlayPermission: true,
    ));

    expect(find.text('Dynamic Island'), findsOneWidget);
  });
}
