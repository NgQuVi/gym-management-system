import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../../membership/presentation/providers/membership_provider.dart';

class PublicPackagesPage extends ConsumerWidget {
  const PublicPackagesPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final packages = ref.watch(guestMembershipPackagesProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Gói tập')),
      body: packages.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (_, _) => Center(child: TextButton(
          onPressed: () => ref.invalidate(guestMembershipPackagesProvider),
          child: const Text('Không tải được gói tập. Thử lại'),
        )),
        data: (items) => ListView.builder(
          itemCount: items.length,
          itemBuilder: (context, index) {
            final item = items[index];
            return ListTile(title: Text(item.name),
              subtitle: Text('${item.durationLabel} • ${item.ptSessionsIncluded} buổi PT\n${item.description}'),
              trailing: Text(item.priceFormatted));
          },
        ),
      ),
    );
  }
}
