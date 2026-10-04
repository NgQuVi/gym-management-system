import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';
import '../providers/workout_history_provider.dart';

class WorkoutHistoryPage extends ConsumerWidget {
  const WorkoutHistoryPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final historyAsync = ref.watch(workoutHistoryProvider);

    return Scaffold(
      backgroundColor: const Color(0xFFF8FAFC),
      appBar: AppBar(
        title: const Text('Lịch sử tập luyện', style: TextStyle(color: Color(0xFF1E293B), fontWeight: FontWeight.bold, fontSize: 18)),
        backgroundColor: Colors.white,
        elevation: 0,
        iconTheme: const IconThemeData(color: Color(0xFF1E293B)),
      ),
      body: historyAsync.when(
        data: (records) {
          if (records.isEmpty) {
            return const Center(child: Text('Chưa có lịch sử tập luyện.'));
          }

          // Sort descending by checkInTime
          records.sort((a, b) {
            final tA = DateTime.parse(a['checkInTime'] as String);
            final tB = DateTime.parse(b['checkInTime'] as String);
            return tB.compareTo(tA);
          });

          // Compute chart data (last 7 days sessions count)
          final today = DateTime.now();
          final last7Days = List.generate(7, (index) => today.subtract(Duration(days: 6 - index)));
          final dateFormat = DateFormat('dd/MM');
          final chartLabels = last7Days.map((d) => dateFormat.format(d)).toList();
          final chartData = List.filled(7, 0);

          for (final record in records) {
            final date = DateTime.parse(record['checkInTime'] as String).toLocal();
            for (int i = 0; i < 7; i++) {
              if (date.year == last7Days[i].year &&
                  date.month == last7Days[i].month &&
                  date.day == last7Days[i].day) {
                chartData[i]++;
                break;
              }
            }
          }

          final maxData = chartData.reduce((a, b) => a > b ? a : b);
          final maxChartValue = maxData > 0 ? maxData : 1;

          return CustomScrollView(
            slivers: [
              SliverToBoxAdapter(
                child: Padding(
                  padding: const EdgeInsets.all(16.0),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Text(
                        'Số buổi tập (7 ngày qua)',
                        style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Color(0xFF1E293B)),
                      ),
                      const SizedBox(height: 16),
                      Container(
                        height: 200,
                        padding: const EdgeInsets.all(16),
                        decoration: BoxDecoration(
                          color: Colors.white,
                          borderRadius: BorderRadius.circular(16),
                          boxShadow: const [BoxShadow(color: Color(0x0A000000), blurRadius: 10)],
                        ),
                        child: Row(
                          crossAxisAlignment: CrossAxisAlignment.end,
                          mainAxisAlignment: MainAxisAlignment.spaceAround,
                          children: List.generate(7, (index) {
                            final value = chartData[index];
                            final heightPercent = value / maxChartValue;
                            return Column(
                              mainAxisAlignment: MainAxisAlignment.end,
                              children: [
                                if (value > 0)
                                  Text(
                                    value.toString(),
                                    style: const TextStyle(fontSize: 12, fontWeight: FontWeight.bold, color: Color(0xFF0F3277)),
                                  ),
                                const SizedBox(height: 4),
                                Container(
                                  width: 24,
                                  height: 120 * heightPercent + 4,
                                  decoration: BoxDecoration(
                                    color: value > 0 ? const Color(0xFF0F3277) : const Color(0xFFE2E8F0),
                                    borderRadius: BorderRadius.circular(4),
                                  ),
                                ),
                                const SizedBox(height: 8),
                                Text(
                                  chartLabels[index],
                                  style: const TextStyle(fontSize: 10, color: Color(0xFF64748B)),
                                ),
                              ],
                            );
                          }),
                        ),
                      ),
                      const SizedBox(height: 24),
                      const Text(
                        'Nhật ký Check-in / Out',
                        style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Color(0xFF1E293B)),
                      ),
                    ],
                  ),
                ),
              ),
              SliverList(
                delegate: SliverChildBuilderDelegate(
                  (context, index) {
                    final record = records[index];
                    final checkInTime = DateTime.parse(record['checkInTime'] as String).toLocal();
                    final checkOutTime = record['checkOutTime'] != null
                        ? DateTime.parse(record['checkOutTime'] as String).toLocal()
                        : null;

                    String durationText = '--';
                    if (checkOutTime != null) {
                      final duration = checkOutTime.difference(checkInTime);
                      final hours = duration.inHours;
                      final minutes = duration.inMinutes.remainder(60);
                      if (hours > 0) {
                        durationText = '${hours}h ${minutes}p';
                      } else {
                        durationText = '${minutes}p';
                      }
                    }

                    return Container(
                      margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                      padding: const EdgeInsets.all(16),
                      decoration: BoxDecoration(
                        color: Colors.white,
                        borderRadius: BorderRadius.circular(16),
                        boxShadow: const [BoxShadow(color: Color(0x0A000000), blurRadius: 10)],
                      ),
                      child: Row(
                        children: [
                          Container(
                            width: 48,
                            height: 48,
                            decoration: BoxDecoration(
                              color: const Color(0xFFE7EDFF),
                              borderRadius: BorderRadius.circular(12),
                            ),
                            child: const Icon(Icons.fitness_center, color: Color(0xFF0F3277)),
                          ),
                          const SizedBox(width: 16),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  DateFormat('EEEE, dd/MM/yyyy', 'vi').format(checkInTime),
                                  style: const TextStyle(fontWeight: FontWeight.bold, color: Color(0xFF1E293B)),
                                ),
                                const SizedBox(height: 4),
                                Row(
                                  children: [
                                    const Icon(Icons.login, size: 14, color: Color(0xFF10B981)),
                                    const SizedBox(width: 4),
                                    Text(
                                      DateFormat('HH:mm').format(checkInTime),
                                      style: const TextStyle(fontSize: 13, color: Color(0xFF64748B)),
                                    ),
                                    const SizedBox(width: 12),
                                    const Icon(Icons.logout, size: 14, color: Color(0xFFF43F5E)),
                                    const SizedBox(width: 4),
                                    Text(
                                      checkOutTime != null ? DateFormat('HH:mm').format(checkOutTime) : '--:--',
                                      style: const TextStyle(fontSize: 13, color: Color(0xFF64748B)),
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),
                          Column(
                            crossAxisAlignment: CrossAxisAlignment.end,
                            children: [
                              const Text('Thời gian', style: TextStyle(fontSize: 12, color: Color(0xFF64748B))),
                              const SizedBox(height: 2),
                              Text(
                                durationText,
                                style: const TextStyle(fontWeight: FontWeight.bold, color: Color(0xFF0F3277), fontSize: 16),
                              ),
                            ],
                          ),
                        ],
                      ),
                    );
                  },
                  childCount: records.length,
                ),
              ),
              const SliverPadding(padding: EdgeInsets.only(bottom: 24)),
            ],
          );
        },
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stack) => Center(child: Text('Lỗi: $error')),
      ),
    );
  }
}
