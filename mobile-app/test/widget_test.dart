import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/main.dart';

void main() {
  testWidgets('renders the project skeleton', (tester) async {
    await tester.pumpWidget(const GymManagementApp());
    expect(find.text('Gym Management — Initial Project Skeleton'), findsOneWidget);
  });
}