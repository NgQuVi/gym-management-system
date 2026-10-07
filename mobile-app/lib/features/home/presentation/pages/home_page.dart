import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../../auth/domain/auth_user.dart';
import '../../../auth/presentation/providers/auth_provider.dart';
import '../../../gym/domain/gym_models.dart';
import '../../../gym/presentation/pages/account_page.dart';
import '../../../gym/presentation/pages/member_appointments_page.dart';
import '../../../gym/presentation/pages/member_trainers_page.dart';
import '../../../gym/presentation/pages/notifications_page.dart';
import '../../../gym/presentation/pages/trainer_availability_page.dart';
import '../../../gym/presentation/pages/trainer_bookings_page.dart';
import '../../../gym/presentation/providers/gym_providers.dart';
import '../../../gym/presentation/widgets/gym_widgets.dart';
import '../../../profile/presentation/pages/profile_page.dart';
import '../../../membership/presentation/pages/membership_packages_page.dart';
import '../../../profile/presentation/pages/workout_history_page.dart';
import '../../../membership/presentation/pages/membership_hold_request_page.dart';
import '../../../chat/presentation/pages/chat_page.dart';
import '../../../chat/presentation/providers/chat_provider.dart';

import '../../../profile/presentation/widgets/check_in_qr_dialog.dart';
import '../../../profile/presentation/widgets/add_measurement_dialog.dart';

class HomePage extends ConsumerStatefulWidget {
  const HomePage({super.key});
  @override
  ConsumerState<HomePage> createState() => _HomePageState();
}

class _HomePageState extends ConsumerState<HomePage> {
  int selectedIndex = 0;
  String? activeAccountId;
  final visitedIndexes = <int>{0};

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(authProvider).value?.session?.user;
    if (user == null) return const Scaffold(body: LoadingOrError());
    if (activeAccountId != user.id) {
      activeAccountId = user.id;
      selectedIndex = 0;
      visitedIndexes
        ..clear()
        ..add(0);
    }
    final isTrainer = user.role == UserRole.trainer;
    final pages = isTrainer
        ? <Widget>[
            _Dashboard(user: user, trainer: true, onNavigate: _navigate),
            const TrainerAvailabilityPage(),
            const TrainerBookingsPage(),
            const NotificationsPage(),
            AccountPage(user: user),
          ]
        : user.role == UserRole.member
        ? <Widget>[
            _Dashboard(user: user, trainer: false, onNavigate: _navigate),
            const MemberTrainersPage(),
            const MemberAppointmentsPage(),
            const NotificationsPage(),
            const ProfilePage(),
          ]
        : <Widget>[_OtherRoleDashboard(user: user, onNavigate: _navigate), AccountPage(user: user)];
    if (selectedIndex >= pages.length) selectedIndex = 0;
    return Scaffold(
      body: SafeArea(
        bottom: false,
        child: IndexedStack(
          index: selectedIndex,
          children: List.generate(
            pages.length,
            (index) => visitedIndexes.contains(index)
                ? pages[index]
                : const SizedBox.shrink(),
          ),
        ),
      ),
      floatingActionButton: user.role == UserRole.member && selectedIndex == 0 ? FloatingActionButton.extended(
        onPressed: () {
          showDialog(
            context: context,
            builder: (_) => const CheckInQRDialog(),
          );
        },
        backgroundColor: AppTheme.primary,
        icon: const Icon(Icons.qr_code_scanner, color: Colors.white),
        label: const Text('Check-in / Out', style: TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
      ) : null,
      bottomNavigationBar: NavigationBar(
        height: 68,
        selectedIndex: selectedIndex,
        indicatorColor: const Color(0xFFE7EDFF),
        onDestinationSelected: _navigate,
        labelBehavior: NavigationDestinationLabelBehavior.alwaysShow,
        destinations: isTrainer
            ? const [
                NavigationDestination(
                  icon: Icon(Icons.home_outlined),
                  selectedIcon: Icon(Icons.home),
                  label: 'Trang chủ',
                ),
                NavigationDestination(
                  icon: Icon(Icons.event_available_outlined),
                  label: 'Khả dụng',
                ),
                NavigationDestination(
                  icon: Icon(Icons.calendar_month_outlined),
                  label: 'Lịch dạy',
                ),
                NavigationDestination(
                  icon: Icon(Icons.notifications_none),
                  selectedIcon: Icon(Icons.notifications),
                  label: 'Thông báo',
                ),
                NavigationDestination(
                  icon: Icon(Icons.account_circle_outlined),
                  label: 'Tài khoản',
                ),
              ]
            : user.role == UserRole.member
            ? const [
                NavigationDestination(
                  icon: Icon(Icons.home_outlined),
                  selectedIcon: Icon(Icons.home),
                  label: 'Trang chủ',
                ),
                NavigationDestination(
                  icon: Icon(Icons.sports_gymnastics_outlined),
                  label: 'PT',
                ),
                NavigationDestination(
                  icon: Icon(Icons.calendar_month_outlined),
                  label: 'Lịch hẹn',
                ),
                NavigationDestination(
                  icon: Icon(Icons.notifications_none),
                  selectedIcon: Icon(Icons.notifications),
                  label: 'Thông báo',
                ),
                NavigationDestination(
                  icon: Icon(Icons.account_circle_outlined),
                  label: 'Tài khoản',
                ),
              ]
            : const [
                NavigationDestination(
                  icon: Icon(Icons.home_outlined),
                  label: 'Trang chủ',
                ),
                NavigationDestination(
                  icon: Icon(Icons.account_circle_outlined),
                  label: 'Tài khoản',
                ),
              ],
      ),
    );
  }

  void _navigate(int index) {
    setState(() {
      selectedIndex = index;
      visitedIndexes.add(index);
    });
    
    final user = ref.read(authProvider).value?.session?.user;
    if (user != null) {
      String contextName = 'Trang chủ';
      if (user.role == UserRole.trainer) {
        if (index == 1) contextName = 'Khả dụng';
        if (index == 2) contextName = 'Lịch dạy';
        if (index == 3) contextName = 'Thông báo';
        if (index == 4) contextName = 'Tài khoản';
      } else if (user.role == UserRole.member) {
        if (index == 1) contextName = 'Danh sách PT';
        if (index == 2) contextName = 'Lịch hẹn PT';
        if (index == 3) contextName = 'Thông báo';
        if (index == 4) contextName = 'Tài khoản';
      } else {
        if (index == 1) contextName = 'Tài khoản';
      }
      ref.read(chatContextProvider.notifier).setContext(contextName);
    }
  }
}

class _OtherRoleDashboard extends StatelessWidget {
  const _OtherRoleDashboard({required this.user, required this.onNavigate});
  final AuthUser user;
  final ValueChanged<int> onNavigate;

  @override
  Widget build(BuildContext context) => ListView(
    padding: const EdgeInsets.fromLTRB(14, 8, 14, 100),
    children: [
      _Greeting(user: user, onTap: () => onNavigate(1)),
      const SizedBox(height: 18),
      Container(
        padding: const EdgeInsets.all(18),
        decoration: BoxDecoration(
          color: const Color(0xFFF0F1FF),
          borderRadius: BorderRadius.circular(14),
        ),
        child: const Row(
          children: [
            Icon(Icons.verified_user_outlined, color: AppTheme.primary),
            SizedBox(width: 10),
            Expanded(
              child: Text(
                'Các chức năng vận hành đầy đủ được cung cấp trên Web Console.',
                style: TextStyle(color: Color(0xFF4D5365)),
              ),
            ),
          ],
        ),
      ),
    ],
  );
}

class _Dashboard extends ConsumerWidget {
  const _Dashboard({
    required this.user,
    required this.trainer,
    required this.onNavigate,
  });
  final AuthUser user;
  final bool trainer;
  final ValueChanged<int> onNavigate;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final bookings = trainer
        ? ref.watch(trainerBookingsProvider)
        : ref.watch(memberBookingsProvider);
    return RefreshIndicator(
      onRefresh: () {
        ref.invalidate(notificationsProvider);
        return trainer
            ? ref.refresh(trainerBookingsProvider.future).then<void>((_) {})
            : ref.refresh(memberBookingsProvider.future).then<void>((_) {});
      },
      child: ListView(
        padding: const EdgeInsets.fromLTRB(14, 8, 14, 100),
        children: [
          _Greeting(user: user, onTap: () => onNavigate(4)),
          const SizedBox(height: 15),
          _HeroCard(trainer: trainer, bookings: bookings.value ?? const []),
          const SizedBox(height: 25),
          const SectionTitle('Tiện ích'),
          const SizedBox(height: 12),
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: trainer
                  ? [
                      _Utility(
                        icon: Icons.event_available_outlined,
                        label: 'Khả dụng',
                        onTap: () => onNavigate(1),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.inbox_outlined,
                        label: 'Yêu cầu',
                        onTap: () => onNavigate(2),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.calendar_month_outlined,
                        label: 'Lịch dạy',
                        onTap: () => onNavigate(2),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.notifications_none_rounded,
                        label: 'Thông báo',
                        onTap: () => onNavigate(3),
                      ),
                    ]
                  : [
                      _Utility(
                        icon: Icons.smart_toy_outlined,
                        label: 'Trợ lý AI',
                        onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const ChatPage())),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.sports_gymnastics_outlined,
                        label: 'Chọn PT',
                        onTap: () => onNavigate(1),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.card_membership_outlined,
                        label: 'Gói tập',
                        onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const MembershipPackagesPage())),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.history,
                        label: 'Lịch sử tập',
                        onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const WorkoutHistoryPage())),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.monitor_weight_outlined,
                        label: 'Đo InBody',
                        onTap: () => showDialog(
                          context: context,
                          builder: (_) => const AddMeasurementDialog(),
                        ),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.pause_circle_outline,
                        label: 'Bảo lưu',
                        onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => const MembershipHoldRequestPage())),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.calendar_month_outlined,
                        label: 'Lịch hẹn',
                        onTap: () => onNavigate(2),
                      ),
                      const SizedBox(width: 24),
                      _Utility(
                        icon: Icons.notifications_none_rounded,
                        label: 'Thông báo',
                        onTap: () => onNavigate(3),
                      ),
                    ],
            ),
          ),
          const SizedBox(height: 25),
          SectionTitle(trainer ? 'Lịch dạy sắp tới' : 'Lịch hẹn sắp tới'),
          const SizedBox(height: 11),
          bookings.when(
            loading: () => const SizedBox(height: 120, child: LoadingOrError()),
            error: (error, _) =>
                SizedBox(height: 120, child: LoadingOrError(error: error)),
            data: (items) {
              final upcoming =
                  items
                      .where(
                        (item) =>
                            item.startAt.isAfter(DateTime.now()) &&
                            (item.status == BookingStatus.pending ||
                                item.status == BookingStatus.confirmed),
                      )
                      .toList()
                    ..sort((a, b) => a.startAt.compareTo(b.startAt));
              return upcoming.isEmpty
                  ? EmptyState(
                      icon: Icons.event_note_outlined,
                      message: trainer
                          ? 'Chưa có lịch dạy sắp tới'
                          : 'Bạn chưa có lịch PT sắp tới',
                    )
                  : _UpcomingCard(
                      booking: upcoming.first,
                      trainer: trainer,
                      onTap: () => onNavigate(2),
                    );
            },
          ),
        ],
      ),
    );
  }
}

class _Greeting extends StatelessWidget {
  const _Greeting({required this.user, this.onTap});
  final AuthUser user;
  final VoidCallback? onTap;
  @override
  Widget build(BuildContext context) => Row(
    children: [
      InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(30),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            AvatarImage(name: user.fullName, radius: 22),
            const SizedBox(width: 10),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'Xin chào,',
                  style: TextStyle(fontSize: 12, color: Color(0xFF676E80)),
                ),
                Text(
                  user.fullName,
                  style: const TextStyle(
                    fontSize: 20,
                    fontWeight: FontWeight.w800,
                    color: Color(0xFF202638),
                  ),
                ),
              ],
            ),
            const SizedBox(width: 6),
            const Icon(
              Icons.chevron_right_rounded,
              size: 20,
              color: Color(0xFF9DA5B8),
            ),
          ],
        ),
      ),
      const Spacer(),
      Container(
        padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 5),
        decoration: BoxDecoration(
          color: const Color(0xFFE7EDFF),
          borderRadius: BorderRadius.circular(12),
        ),
        child: Text(
          user.role == UserRole.trainer ? 'PT' : 'MEMBER',
          style: const TextStyle(
            fontSize: 9,
            color: AppTheme.primary,
            fontWeight: FontWeight.w800,
          ),
        ),
      ),
    ],
  );
}

class _HeroCard extends StatelessWidget {
  const _HeroCard({required this.trainer, required this.bookings});
  final bool trainer;
  final List<PtBooking> bookings;
  @override
  Widget build(BuildContext context) {
    final pending = bookings
        .where((item) => item.status == BookingStatus.pending)
        .length;
    final confirmed = bookings
        .where(
          (item) =>
              item.status == BookingStatus.confirmed &&
              item.startAt.isAfter(DateTime.now()),
        )
        .length;
    final remaining = trainer || bookings.isEmpty
        ? null
        : bookings.first.remainingPtSessions;
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(20),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(14),
        gradient: const LinearGradient(
          colors: [Color(0xFF0878FF), Color(0xFF284ED8)],
        ),
        boxShadow: const [
          BoxShadow(
            color: Color(0x55245DE8),
            blurRadius: 12,
            offset: Offset(0, 7),
          ),
        ],
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            trainer ? 'TỔNG QUAN LỊCH DẠY' : 'GÓI PT HIỆN TẠI',
            style: const TextStyle(color: Color(0xFFDCE8FF), fontSize: 11),
          ),
          const SizedBox(height: 11),
          Text(
            trainer
                ? '$confirmed BUỔI SẮP TỚI'
                : remaining == null
                ? 'SẴN SÀNG LUYỆN TẬP'
                : '$remaining LƯỢT PT CÒN LẠI',
            style: const TextStyle(
              color: Colors.white,
              fontSize: 23,
              fontWeight: FontWeight.w800,
            ),
          ),
          const SizedBox(height: 7),
          Text(
            trainer
                ? '$pending yêu cầu đang chờ xác nhận'
                : 'Đặt lịch với huấn luyện viên phù hợp với bạn',
            style: const TextStyle(color: Color(0xFFDCE8FF), fontSize: 11),
          ),
        ],
      ),
    );
  }
}

class _Utility extends StatelessWidget {
  const _Utility({
    required this.icon,
    required this.label,
    required this.onTap,
  });
  final IconData icon;
  final String label;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) => InkWell(
    onTap: onTap,
    borderRadius: BorderRadius.circular(13),
    child: SizedBox(
      width: 65,
      child: Column(
        children: [
          Container(
            width: 47,
            height: 47,
            decoration: BoxDecoration(
              color: const Color(0xFFE9EEFF),
              borderRadius: BorderRadius.circular(13),
            ),
            child: Icon(icon, color: AppTheme.primary, size: 23),
          ),
          const SizedBox(height: 7),
          Text(
            label,
            maxLines: 1,
            style: const TextStyle(fontSize: 10, fontWeight: FontWeight.w600),
          ),
        ],
      ),
    ),
  );
}

class _UpcomingCard extends StatelessWidget {
  const _UpcomingCard({
    required this.booking,
    required this.trainer,
    required this.onTap,
  });
  final PtBooking booking;
  final bool trainer;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) => InkWell(
    onTap: onTap,
    borderRadius: BorderRadius.circular(14),
    child: Container(
      padding: const EdgeInsets.all(13),
      decoration: BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.circular(14),
        boxShadow: const [BoxShadow(color: Color(0x0D000000), blurRadius: 8)],
      ),
      child: Row(
        children: [
          AvatarImage(
            name: trainer ? booking.memberName : booking.trainerName,
            url: trainer ? booking.memberAvatarUrl : booking.trainerAvatarUrl,
            radius: 27,
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  trainer ? booking.memberName : booking.trainerName,
                  style: const TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.w800,
                  ),
                ),
                const SizedBox(height: 6),
                Text(
                  '${formatTime(booking.startAt)} - ${formatTime(booking.endAt)} • ${formatDate(booking.startAt)}',
                  style: const TextStyle(fontSize: 11),
                ),
              ],
            ),
          ),
          StatusChip(booking.status),
        ],
      ),
    ),
  );
}
