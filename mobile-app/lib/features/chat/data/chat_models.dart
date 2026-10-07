import '../../membership/data/models/membership_package_model.dart';

class ChatMessage {
  const ChatMessage({required this.text, required this.isMine});

  final String text;
  final bool isMine;
}

class ChatReply {
  const ChatReply({
    required this.answer,
    required this.suggestedQuestions,
    required this.suggestedPackages,
  });

  final String answer;
  final List<String> suggestedQuestions;
  final List<MembershipPackageModel> suggestedPackages;

  factory ChatReply.fromJson(Map<String, dynamic> json) => ChatReply(
    answer: json['answer'] as String? ?? 'Mình chưa thể trả lời câu hỏi này.',
    suggestedQuestions: (json['suggestedQuestions'] as List? ?? const [])
        .whereType<String>()
        .toList(),
    suggestedPackages: (json['suggestedPackages'] as List? ?? const [])
        .map((item) => MembershipPackageModel.fromJson(
              Map<String, dynamic>.from(item as Map),
            ))
        .toList(),
  );
}
