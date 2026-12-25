import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:gym_mobile/features/auth/data/auth_remote_data_source.dart';
import 'package:gym_mobile/features/auth/data/auth_token_storage.dart';
import 'package:gym_mobile/features/auth/domain/auth_session.dart';
import 'package:gym_mobile/features/auth/domain/auth_user.dart';
import 'package:gym_mobile/features/auth/presentation/providers/auth_provider.dart';
import 'package:gym_mobile/features/gym/data/gym_repository.dart';
import 'package:gym_mobile/features/gym/domain/gym_models.dart';
import 'package:gym_mobile/features/gym/presentation/pages/account_page.dart';
import 'package:gym_mobile/features/gym/presentation/pages/member_appointments_page.dart';
import 'package:gym_mobile/features/gym/presentation/pages/member_trainers_page.dart';
import 'package:gym_mobile/features/gym/presentation/pages/notifications_page.dart';
import 'package:gym_mobile/features/gym/presentation/pages/trainer_bookings_page.dart';
import 'package:gym_mobile/features/gym/presentation/providers/gym_providers.dart';

const _trainerUser = AuthUser(
  id: 'trainer-1',
  fullName: 'PT An',
  phone: '0900000001',
  email: 'an@test.local',
  role: UserRole.trainer,
);

TrainerInfo _trainer({int reviews = 0, String certificate = ''}) => TrainerInfo(
  id: 'trainer-1',
  fullName: 'PT An',
  phone: '0900000001',
  email: 'an@test.local',
  employeeCode: 'PT-001',
  hireDate: null,
  specialization: 'Gym',
  experienceYears: 5,
  certificate: certificate,
  biography: '',
  avatarUrl: null,
  averageRating: reviews == 0 ? 0 : 4.8,
  reviewCount: reviews,
);

PtBooking _booking(
  String id,
  String memberName,
  DateTime startAt, {
  BookingStatus status = BookingStatus.pending,
  String? reason,
}) => PtBooking(
  id: id,
  memberId: 'member-$id',
  memberName: memberName,
  memberPhone: '0900000002',
  memberEmail: 'member@test.local',
  memberAvatarUrl: null,
  trainerId: 'trainer-1',
  trainerName: 'PT An',
  trainerAvatarUrl: null,
  availabilityId: 'slot-$id',
  startAt: startAt,
  endAt: startAt.add(const Duration(hours: 1)),
  status: status,
  rejectionReason: reason,
  cancelReason: null,
  ratingStars: null,
  reviewComment: null,
  remainingPtSessions: 3,
);

void main() {
  testWidgets('trainer search explains when no specialization matches', (
    tester,
  ) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          trainersProvider.overrideWith((_) async => [_trainer()]),
        ],
        child: const MaterialApp(home: MemberTrainersPage()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.enterText(find.byType(TextField), 'Bơi lội nghệ thuật');
    await tester.pumpAndSettle();

    expect(find.text('Không tìm thấy huấn luyện viên phù hợp'), findsOneWidget);
    expect(find.text('PT An'), findsNothing);
    expect(tester.takeException(), isNull);
  });

  testWidgets(
    'new trainer profile shows explicit empty certificate and rating',
    (tester) async {
      await tester.pumpWidget(
        ProviderScope(
          overrides: [
            trainerProfileProvider.overrideWith((_) async => _trainer()),
          ],
          child: const MaterialApp(
            home: Scaffold(body: AccountPage(user: _trainerUser)),
          ),
        ),
      );
      await tester.pumpAndSettle();

      expect(find.text('Chưa cập nhật chứng chỉ'), findsOneWidget);
      expect(find.text('Chưa có đánh giá'), findsOneWidget);
      expect(tester.takeException(), isNull);
    },
  );

  testWidgets('trainer profile displays its average rating', (tester) async {
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          trainerProfileProvider.overrideWith(
            (_) async => _trainer(reviews: 5, certificate: 'NASM-CPT'),
          ),
        ],
        child: const MaterialApp(
          home: Scaffold(body: AccountPage(user: _trainerUser)),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('NASM-CPT'), findsOneWidget);
    expect(find.text('4.8/5 (5 đánh giá)'), findsOneWidget);
  });

  testWidgets('pending requests are displayed with the nearest first', (
    tester,
  ) async {
    final near = DateTime.now().add(const Duration(days: 1));
    final far = DateTime.now().add(const Duration(days: 2));
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          trainerBookingsProvider.overrideWith(
            (_) async => [
              _booking('far', 'Hội viên xa', far),
              _booking('near', 'Hội viên gần', near),
            ],
          ),
        ],
        child: const MaterialApp(home: TrainerBookingsPage()),
      ),
    );
    await tester.pumpAndSettle();

    expect(
      tester.getTopLeft(find.text('Hội viên gần')).dy,
      lessThan(tester.getTopLeft(find.text('Hội viên xa')).dy),
    );
  });

  testWidgets('member can read all 250 characters of a rejection reason', (
    tester,
  ) async {
    final reason = ('Lý do từ chối ' * 17).padRight(250, 'x');
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          memberBookingsProvider.overrideWith(
            (_) async => [
              _booking(
                'rejected',
                'Hội viên',
                DateTime.now().add(const Duration(days: 1)),
                status: BookingStatus.rejected,
                reason: reason,
              ),
            ],
          ),
        ],
        child: const MaterialApp(
          home: Scaffold(body: MemberAppointmentsPage()),
        ),
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.text('Đã hủy'));
    await tester.pumpAndSettle();

    final text = tester.widget<Text>(find.text(reason));
    expect(text.maxLines, isNull);
    expect(text.overflow, isNull);
  });

  testWidgets('booking notification opens the referenced booking', (
    tester,
  ) async {
    final repository = _FakeGymRepository();
    final notification = AppNotification(
      id: 'notification-1',
      title: 'Yêu cầu đặt lịch PT mới',
      content: 'Hội viên đã đặt lịch',
      read: false,
      createdAt: DateTime.now(),
      referenceId: 'booking-near',
    );
    await tester.pumpWidget(
      ProviderScope(
        overrides: [
          authProvider.overrideWith(_TrainerAuthController.new),
          gymRepositoryProvider.overrideWithValue(repository),
          notificationsProvider.overrideWith(
            () => _TestNotifications(notification),
          ),
          trainerBookingsProvider.overrideWith(
            (_) async => [
              _booking(
                'booking-near',
                'Hội viên đúng',
                DateTime.now().add(const Duration(days: 1)),
              ),
            ],
          ),
        ],
        child: const MaterialApp(home: NotificationsPage()),
      ),
    );
    await tester.pumpAndSettle();

    await tester.tap(find.text('Yêu cầu đặt lịch PT mới'));
    await tester.pumpAndSettle();

    expect(repository.readId, 'notification-1');
    expect(find.text('Chi tiết lịch hẹn'), findsOneWidget);
    expect(find.text('Hội viên đúng'), findsWidgets);
    expect(tester.takeException(), isNull);
  });
}

class _FakeGymRepository extends GymRepository {
  _FakeGymRepository()
    : super(
        AuthRemoteDataSource(AuthTokenStorage(const FlutterSecureStorage())),
      );

  String? readId;

  @override
  Future<void> markNotificationRead(String id) async {
    readId = id;
  }
}

class _TrainerAuthController extends AuthController {
  @override
  Future<AuthState> build() async => const AuthState(
    session: AuthSession(
      accessToken: 'access',
      refreshToken: 'refresh',
      mustChangePassword: false,
      user: _trainerUser,
    ),
  );
}

class _TestNotifications extends NotificationsController {
  _TestNotifications(this.notification);
  final AppNotification notification;

  @override
  Future<List<AppNotification>> build() async => [notification];
}
