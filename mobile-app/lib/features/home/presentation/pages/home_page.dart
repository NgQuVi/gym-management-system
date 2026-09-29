import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../../core/theme/app_theme.dart';
import '../../../auth/domain/auth_user.dart';
import '../../../auth/presentation/providers/auth_provider.dart';
import '../../../profile/presentation/pages/profile_page.dart';

class HomePage extends ConsumerStatefulWidget {
  const HomePage({super.key});

  @override
  ConsumerState<HomePage> createState() => _HomePageState();
}

class _HomePageState extends ConsumerState<HomePage> {
  int _selectedIndex = 0;

  static const _memberUtilities = <(IconData, String)>[
    (Icons.event_available_outlined, 'Đặt lịch PT'),
    (Icons.calendar_month_outlined, 'Lịch hẹn'),
    (Icons.card_membership_outlined, 'Gói tập'),
    (Icons.notifications_none_rounded, 'Thông báo'),
    (Icons.workspace_premium_outlined, 'HLV riêng'),
  ];

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(authProvider).value?.session?.user;
    final utilities = [
      ..._memberUtilities,
      if (user?.role == UserRole.trainer)
        (Icons.sports_gymnastics_outlined, 'Quản lý học viên'),
    ];
    return Scaffold(
      body: _selectedIndex == 4 ? const ProfilePage() : SafeArea(
        bottom: false,
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(14, 8, 14, 24),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              _Greeting(user: user),
              if (user?.role == UserRole.trainer) ...[
                const SizedBox(height: 12),
                const _RoleNotice(
                  text: 'Chế độ huấn luyện viên • Quản lý lịch và học viên',
                ),
              ] else if (user?.role == UserRole.receptionist ||
                  user?.role == UserRole.admin) ...[
                const SizedBox(height: 12),
                const _RoleNotice(
                  text: 'Các chức năng vận hành đầy đủ được cung cấp trên Web Console.',
                ),
              ],
              const SizedBox(height: 18),
              const _MembershipCard(),
              const SizedBox(height: 26),
              const Text(
                'Tiện ích',
                style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 12),
              SizedBox(
                height: 76,
                child: ListView.separated(
                  scrollDirection: Axis.horizontal,
                  itemCount: utilities.length,
                  separatorBuilder: (_, _) => const SizedBox(width: 14),
                  itemBuilder: (context, index) => _UtilityItem(
                    icon: utilities[index].$1,
                    label: utilities[index].$2,
                  ),
                ),
              ),
              const SizedBox(height: 22),
              const _SectionHeader(title: 'Lịch hẹn sắp tới', showDot: true),
              const SizedBox(height: 10),
              const _AppointmentCard(),
              const SizedBox(height: 26),
              const _SectionHeader(title: 'Gói tập'),
              const SizedBox(height: 2),
              const Text(
                'Hạng thẻ hội viên tiêu chuẩn & nâng cấp',
                style: TextStyle(fontSize: 11, color: Color(0xFF73798B)),
              ),
              const SizedBox(height: 12),
              SizedBox(
                height: 258,
                child: ListView.separated(
                  scrollDirection: Axis.horizontal,
                  clipBehavior: Clip.none,
                  itemCount: 3,
                  separatorBuilder: (_, _) => const SizedBox(width: 12),
                  itemBuilder: (context, index) => _PackageCard(
                    duration: index == 0
                        ? '1 THÁNG'
                        : index == 1
                        ? '3 THÁNG'
                        : '12 THÁNG',
                    title: index == 0
                        ? 'GÓI THÁNG'
                        : index == 1
                        ? 'GÓI 3 THÁNG'
                        : 'GÓI NĂM',
                    description: index == 0
                        ? 'Phù hợp cho người mới bắt đầu làm quen môi trường gym.'
                        : index == 1
                        ? 'Duy trì thói quen tập luyện và xây dựng nền tảng.'
                        : 'Lựa chọn tiết kiệm cho hành trình dài hạn.',
                    imageUrl: index == 0
                        ? 'https://images.unsplash.com/photo-1534438327276-14e5300c3a48?w=600'
                        : index == 1
                        ? 'https://images.unsplash.com/photo-1571902943202-507ec2618e8f?w=600'
                        : 'https://images.unsplash.com/photo-1540497077202-7c8a3999166f?w=600',
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
      bottomNavigationBar: NavigationBar(
        height: 68,
        selectedIndex: _selectedIndex,
        indicatorColor: const Color(0xFFE7EDFF),
        onDestinationSelected: (value) =>
            setState(() => _selectedIndex = value),
        labelBehavior: NavigationDestinationLabelBehavior.alwaysShow,
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.home_outlined),
            selectedIcon: Icon(Icons.home),
            label: 'Trang chủ',
          ),
          NavigationDestination(
            icon: Icon(Icons.card_membership_outlined),
            label: 'Gói tập',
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
        ],
      ),
    );
  }
}

class _Greeting extends ConsumerWidget {
  const _Greeting({required this.user});
  final AuthUser? user;

  @override
  Widget build(BuildContext context, WidgetRef ref) => Row(
    children: [
      CircleAvatar(
        radius: 22,
        backgroundColor: const Color(0xFFE3E9FF),
        child: Text(
          user?.fullName.isNotEmpty == true
              ? user!.fullName.substring(0, 1).toUpperCase()
              : 'H',
          style: const TextStyle(color: AppTheme.primary, fontSize: 18),
        ),
      ),
      const SizedBox(width: 10),
      Expanded(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'Xin chào,',
              style: TextStyle(fontSize: 12, color: Color(0xFF676E80)),
            ),
            Text(
              user?.fullName ?? 'Hội viên',
              style: const TextStyle(
                fontSize: 20,
                fontWeight: FontWeight.w700,
                color: Color(0xFF202638),
              ),
            ),
          ],
        ),
      ),
      IconButton(
        tooltip: 'Đăng xuất',
        onPressed: () => ref.read(authProvider.notifier).logout(),
        icon: const Icon(Icons.logout, color: Color(0xFF62697C)),
      ),
    ],
  );
}

class _RoleNotice extends StatelessWidget {
  const _RoleNotice({required this.text});
  final String text;

  @override
  Widget build(BuildContext context) => Container(
    width: double.infinity,
    padding: const EdgeInsets.all(12),
    decoration: BoxDecoration(
      color: const Color(0xFFF0F1FF),
      borderRadius: BorderRadius.circular(12),
    ),
    child: Row(
      children: [
        const Icon(
          Icons.verified_user_outlined,
          color: AppTheme.primary,
          size: 20,
        ),
        const SizedBox(width: 8),
        Expanded(
          child: Text(
            text,
            style: const TextStyle(fontSize: 12, color: Color(0xFF4D5365)),
          ),
        ),
      ],
    ),
  );
}

class _MembershipCard extends StatelessWidget {
  const _MembershipCard();

  @override
  Widget build(BuildContext context) => Container(
    width: double.infinity,
    padding: const EdgeInsets.all(20),
    decoration: BoxDecoration(
      borderRadius: BorderRadius.circular(14),
      gradient: const LinearGradient(
        colors: [Color(0xFF0878FF), Color(0xFF284ED8)],
        begin: Alignment.topLeft,
        end: Alignment.bottomRight,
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
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Text(
              'GÓI TẬP HIỆN TẠI',
              style: TextStyle(color: Colors.white, fontSize: 11),
            ),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
              decoration: BoxDecoration(
                color: const Color(0xFF5B8FFF),
                borderRadius: BorderRadius.circular(14),
              ),
              child: const Row(
                children: [
                  CircleAvatar(radius: 3, backgroundColor: Color(0xFF70FFB5)),
                  SizedBox(width: 5),
                  Text(
                    'ĐANG HOẠT ĐỘNG',
                    style: TextStyle(
                      color: Colors.white,
                      fontSize: 9,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ),
          ],
        ),
        const SizedBox(height: 12),
        const Text(
          'GÓI THÁNG',
          style: TextStyle(
            color: Colors.white,
            fontSize: 24,
            fontWeight: FontWeight.w800,
          ),
        ),
        const Text(
          'Hội viên cao cấp • PulseFit Skyview Arena',
          style: TextStyle(color: Color(0xFFDCE8FF), fontSize: 11),
        ),
        const SizedBox(height: 20),
        const Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            _DateInfo(label: 'Bắt đầu', value: '17/09/2026'),
            _DateInfo(label: 'Hết hạn', value: '17/03/2027'),
            _DateInfo(label: 'Còn lại', value: '181 ngày', alignEnd: true),
          ],
        ),
      ],
    ),
  );
}

class _DateInfo extends StatelessWidget {
  const _DateInfo({
    required this.label,
    required this.value,
    this.alignEnd = false,
  });
  final String label;
  final String value;
  final bool alignEnd;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: alignEnd
        ? CrossAxisAlignment.end
        : CrossAxisAlignment.start,
    children: [
      Text(
        label,
        style: const TextStyle(color: Color(0xFFBFD5FF), fontSize: 10),
      ),
      const SizedBox(height: 4),
      Text(
        value,
        style: const TextStyle(
          color: Colors.white,
          fontSize: 12,
          fontWeight: FontWeight.w700,
        ),
      ),
    ],
  );
}

class _UtilityItem extends StatelessWidget {
  const _UtilityItem({required this.icon, required this.label});
  final IconData icon;
  final String label;

  @override
  Widget build(BuildContext context) => SizedBox(
    width: 58,
    child: Column(
      children: [
        Container(
          width: 44,
          height: 44,
          decoration: BoxDecoration(
            color: const Color(0xFFE9EEFF),
            borderRadius: BorderRadius.circular(13),
          ),
          child: Icon(icon, color: AppTheme.primary, size: 22),
        ),
        const SizedBox(height: 7),
        Text(
          label,
          maxLines: 1,
          style: const TextStyle(fontSize: 10, fontWeight: FontWeight.w500),
        ),
      ],
    ),
  );
}

class _SectionHeader extends StatelessWidget {
  const _SectionHeader({required this.title, this.showDot = false});
  final String title;
  final bool showDot;

  @override
  Widget build(BuildContext context) => Row(
    children: [
      Text(
        title,
        style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
      ),
      if (showDot) ...[
        const SizedBox(width: 4),
        const CircleAvatar(radius: 3, backgroundColor: AppTheme.primary),
      ],
      const Spacer(),
      const Text(
        'Xem tất cả',
        style: TextStyle(
          fontSize: 11,
          color: AppTheme.primary,
          fontWeight: FontWeight.w600,
        ),
      ),
    ],
  );
}

class _AppointmentCard extends StatelessWidget {
  const _AppointmentCard();

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.all(12),
    decoration: BoxDecoration(
      color: Colors.white,
      borderRadius: BorderRadius.circular(14),
      boxShadow: const [BoxShadow(color: Color(0x0D000000), blurRadius: 8)],
    ),
    child: Row(
      children: [
        const CircleAvatar(
          radius: 26,
          backgroundImage: NetworkImage(
            'https://images.unsplash.com/photo-1571019613454-1cb2f99b2d8b?w=200',
          ),
        ),
        const SizedBox(width: 12),
        const Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Nguyễn Văn B',
                style: TextStyle(fontSize: 14, fontWeight: FontWeight.w700),
              ),
              SizedBox(height: 6),
              Row(
                children: [
                  Icon(Icons.schedule, size: 14, color: AppTheme.primary),
                  SizedBox(width: 4),
                  Text(
                    '18:00 - 19:00 • 20/09/2026',
                    style: TextStyle(fontSize: 11),
                  ),
                ],
              ),
            ],
          ),
        ),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 5),
          decoration: BoxDecoration(
            color: const Color(0xFFE7EDFF),
            borderRadius: BorderRadius.circular(10),
          ),
          child: const Text(
            'ĐÃ XÁC NHẬN',
            style: TextStyle(
              fontSize: 8,
              color: AppTheme.primary,
              fontWeight: FontWeight.w700,
            ),
          ),
        ),
      ],
    ),
  );
}

class _PackageCard extends StatelessWidget {
  const _PackageCard({
    required this.duration,
    required this.title,
    required this.description,
    required this.imageUrl,
  });
  final String duration;
  final String title;
  final String description;
  final String imageUrl;

  @override
  Widget build(BuildContext context) => Container(
    width: 205,
    clipBehavior: Clip.antiAlias,
    decoration: BoxDecoration(
      color: Colors.white,
      borderRadius: BorderRadius.circular(12),
      boxShadow: const [BoxShadow(color: Color(0x12000000), blurRadius: 8)],
    ),
    child: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Stack(
          alignment: Alignment.bottomLeft,
          children: [
            Image.network(
              imageUrl,
              height: 92,
              width: double.infinity,
              fit: BoxFit.cover,
              errorBuilder: (_, _, _) => Container(
                height: 92,
                color: const Color(0xFFCBD3DF),
                child: const Center(
                  child: Icon(Icons.fitness_center, color: Colors.white),
                ),
              ),
            ),
            Container(
              margin: const EdgeInsets.all(8),
              padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 3),
              color: const Color(0xAA000000),
              child: Text(
                duration,
                style: const TextStyle(
                  color: Colors.white,
                  fontSize: 9,
                  fontWeight: FontWeight.w700,
                ),
              ),
            ),
          ],
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(10, 8, 10, 0),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                title,
                style: const TextStyle(
                  fontSize: 14,
                  fontWeight: FontWeight.w800,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                description,
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(fontSize: 10, height: 1.3),
              ),
              const SizedBox(height: 6),
              Row(
                children: [
                  const Icon(
                    Icons.calendar_today_outlined,
                    size: 12,
                    color: AppTheme.primary,
                  ),
                  const SizedBox(width: 4),
                  Text(
                    'Thời hạn: $duration',
                    style: const TextStyle(
                      fontSize: 9,
                      color: AppTheme.primary,
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
        const Spacer(),
        Padding(
          padding: const EdgeInsets.all(10),
          child: SizedBox(
            width: double.infinity,
            height: 30,
            child: FilledButton(
              onPressed: () {},
              style: FilledButton.styleFrom(
                backgroundColor: const Color(0xFFE7EDFF),
                foregroundColor: AppTheme.primary,
                elevation: 0,
                padding: EdgeInsets.zero,
              ),
              child: const Text('Xem chi tiết', style: TextStyle(fontSize: 10)),
            ),
          ),
        ),
      ],
    ),
  );
}
