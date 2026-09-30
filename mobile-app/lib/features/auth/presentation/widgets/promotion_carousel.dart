import 'package:flutter/material.dart';

import '../../../../core/theme/app_theme.dart';

class PromotionCarousel extends StatefulWidget {
  const PromotionCarousel({super.key});

  @override
  State<PromotionCarousel> createState() => _PromotionCarouselState();
}

class _PromotionCarouselState extends State<PromotionCarousel> {
  static const _promotions = [
    'GÓI 12 THÁNG - VIP MEMBER',
    'GÓI 6 THÁNG - PREMIUM',
    'GÓI 3 THÁNG - STANDARD',
  ];
  late final PageController _pageController;
  int _currentPage = 0;

  @override
  void initState() {
    super.initState();
    _pageController = PageController(initialPage: 3000);
  }

  @override
  void dispose() {
    _pageController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Container(
    height: 221,
    clipBehavior: Clip.antiAlias,
    decoration: BoxDecoration(
      color: Colors.white,
      borderRadius: BorderRadius.circular(13),
      boxShadow: const [
        BoxShadow(
          color: Color(0x1A000000),
          blurRadius: 5,
          offset: Offset(0, 3),
        ),
      ],
    ),
    child: Column(
      children: [
        Expanded(
          child: PageView.builder(
            controller: _pageController,
            onPageChanged: (page) =>
                setState(() => _currentPage = page % _promotions.length),
            itemBuilder: (context, page) {
              final index = page % _promotions.length;
              return _PromotionSlide(title: _promotions[index], index: index);
            },
          ),
        ),
        SizedBox(
          height: 30,
          child: Padding(
            padding: const EdgeInsets.only(left: 12),
            child: Row(
              children: List.generate(
                _promotions.length,
                (index) => AnimatedContainer(
                  duration: const Duration(milliseconds: 220),
                  width: index == _currentPage ? 16 : 6,
                  height: 6,
                  margin: const EdgeInsets.only(right: 6),
                  decoration: BoxDecoration(
                    color: index == _currentPage
                        ? AppTheme.primary
                        : const Color(0xFFD9E3FF),
                    borderRadius: BorderRadius.circular(8),
                  ),
                ),
              ),
            ),
          ),
        ),
      ],
    ),
  );
}

class _PromotionSlide extends StatelessWidget {
  const _PromotionSlide({required this.title, required this.index});
  final String title;
  final int index;

  @override
  Widget build(BuildContext context) {
    const colors = [Color(0xFF313A49), Color(0xFF263B50), Color(0xFF3C354D)];
    return Stack(
      fit: StackFit.expand,
      children: [
        // Thay ColoredBox bằng Image.asset(...) khi bạn thêm ảnh cho từng gói.
        ColoredBox(
          color: colors[index],
          child: const Center(
            child: Icon(Icons.fitness_center, size: 72, color: Colors.white24),
          ),
        ),
        const DecoratedBox(
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.bottomCenter,
              end: Alignment.topCenter,
              colors: [Color(0x550A1424), Colors.transparent],
            ),
          ),
        ),
        Positioned(
          top: 10,
          left: 9,
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 5),
            decoration: BoxDecoration(
              color: AppTheme.primary,
              borderRadius: BorderRadius.circular(18),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                const Icon(
                  Icons.workspace_premium_outlined,
                  color: Colors.white,
                  size: 14,
                ),
                const SizedBox(width: 4),
                Text(
                  title,
                  style: const TextStyle(
                    color: Colors.white,
                    fontSize: 12,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}
