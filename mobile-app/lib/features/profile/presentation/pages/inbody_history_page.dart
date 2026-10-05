import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';
import '../providers/profile_provider.dart';
import '../widgets/add_measurement_dialog.dart';

class InBodyHistoryPage extends ConsumerWidget {
  const InBodyHistoryPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final historyAsync = ref.watch(inBodyHistoryProvider);

    return Scaffold(
      backgroundColor: const Color(0xFFF8FAFC),
      appBar: AppBar(
        title: const Text('Lịch sử đo InBody', style: TextStyle(color: Color(0xFF1E293B), fontWeight: FontWeight.bold, fontSize: 18)),
        backgroundColor: Colors.white,
        elevation: 0,
        iconTheme: const IconThemeData(color: Color(0xFF1E293B)),
      ),
      floatingActionButton: FloatingActionButton(
        onPressed: () {
          showDialog(
            context: context,
            builder: (context) => const AddMeasurementDialog(),
          );
        },
        backgroundColor: const Color(0xFF3B82F6),
        child: const Icon(Icons.add, color: Colors.white),
      ),
      body: historyAsync.when(
        data: (records) {
          if (records.isEmpty) {
            return const Center(child: Text('Chưa có lịch sử đo InBody.'));
          }

          // Sort descending by measuredAt
          records.sort((a, b) {
            final tA = DateTime.parse(a['measuredAt'] as String);
            final tB = DateTime.parse(b['measuredAt'] as String);
            return tB.compareTo(tA);
          });

          return ListView.builder(
            padding: const EdgeInsets.symmetric(vertical: 16),
            itemCount: records.length,
            itemBuilder: (context, index) {
              final record = records[index];
              final measuredAt = DateTime.parse(record['measuredAt'] as String).toLocal();
              final dateStr = DateFormat('dd/MM/yyyy HH:mm').format(measuredAt);
              
              final weight = record['weightKg']?.toString() ?? '--';
              final muscle = record['muscleMassKg']?.toString() ?? '--';
              final fat = record['bodyFatPercent']?.toString() ?? '--';
              final water = record['bodyWaterPercent']?.toString() ?? '--';
              final protein = record['proteinPercent']?.toString() ?? '--';
              final trainer = record['trainerName'] ?? 'Hệ thống';
              final note = record['note'] ?? '';

              return Container(
                margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                padding: const EdgeInsets.all(16),
                decoration: BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.circular(16),
                  boxShadow: const [BoxShadow(color: Color(0x0A000000), blurRadius: 10)],
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Row(
                          children: [
                            const Icon(Icons.calendar_today, size: 16, color: Color(0xFF0F3277)),
                            const SizedBox(width: 8),
                            Text(
                              dateStr,
                              style: const TextStyle(fontWeight: FontWeight.bold, color: Color(0xFF1E293B)),
                            ),
                          ],
                        ),
                        Container(
                          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                          decoration: BoxDecoration(
                            color: const Color(0xFFE7EDFF),
                            borderRadius: BorderRadius.circular(8),
                          ),
                          child: Text(
                            'PT: $trainer',
                            style: const TextStyle(fontSize: 10, color: Color(0xFF0F3277), fontWeight: FontWeight.bold),
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 24),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceAround,
                      children: [
                        _buildMetric('Cân nặng', '$weight kg', Icons.monitor_weight_outlined),
                        _buildMetric('Cơ xương', '$muscle kg', Icons.fitness_center),
                        _buildMetric('Mỡ cơ thể', '$fat %', Icons.local_fire_department_outlined),
                      ],
                    ),
                    const SizedBox(height: 16),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceAround,
                      children: [
                        _buildMetric('Lượng nước', '$water %', Icons.water_drop_outlined),
                        _buildMetric('Protein', '$protein %', Icons.egg_alt_outlined),
                        const SizedBox(width: 60), // placeholder to balance layout
                      ],
                    ),
                    if (note.isNotEmpty) ...[
                      const SizedBox(height: 16),
                      Container(
                        padding: const EdgeInsets.all(12),
                        decoration: BoxDecoration(
                          color: const Color(0xFFF1F5F9),
                          borderRadius: BorderRadius.circular(8),
                        ),
                        child: Row(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            const Icon(Icons.note_alt_outlined, size: 16, color: Color(0xFF64748B)),
                            const SizedBox(width: 8),
                            Expanded(
                              child: Text(
                                note,
                                style: const TextStyle(fontSize: 12, color: Color(0xFF475569)),
                              ),
                            ),
                          ],
                        ),
                      )
                    ]
                  ],
                ),
              );
            },
          );
        },
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (error, stack) => Center(child: Text('Lỗi: $error')),
      ),
    );
  }

  Widget _buildMetric(String label, String value, IconData icon) {
    return Column(
      children: [
        Icon(icon, size: 24, color: const Color(0xFF3B82F6)),
        const SizedBox(height: 8),
        Text(value, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16, color: Color(0xFF1E293B))),
        const SizedBox(height: 4),
        Text(label, style: const TextStyle(fontSize: 12, color: Color(0xFF64748B))),
      ],
    );
  }
}
