enum UserRole { member, trainer, receptionist, admin }

class AuthUser {
  const AuthUser({
    required this.id,
    required this.phone,
    required this.email,
    required this.role,
  });

  final String id;
  final String phone;
  final String email;
  final UserRole role;

  factory AuthUser.fromJson(Map<String, dynamic> json) => AuthUser(
    id: json['id'] as String,
    phone: json['phone'] as String,
    email: json['email'] as String,
    role: UserRole.values.byName((json['role'] as String).toLowerCase()),
  );

  Map<String, dynamic> toJson() => {
    'id': id,
    'phone': phone,
    'email': email,
    'role': role.name.toUpperCase(),
  };
}
