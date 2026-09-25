const toggle = document.querySelector('.password-toggle');
const password = document.querySelector('#password');
const loginForm = document.querySelector('.login-form');
const phone = document.querySelector('#phone');
const temporaryAlert = document.querySelector('.alert--temporary');

if (toggle && password) {
  toggle.addEventListener('click', () => {
    const isVisible = password.type === 'text';
    password.type = isVisible ? 'password' : 'text';
    toggle.setAttribute('aria-pressed', String(!isVisible));
    toggle.setAttribute('aria-label', isVisible ? 'Hiện mật khẩu' : 'Ẩn mật khẩu');
  });
}

if (temporaryAlert) {
  window.setTimeout(() => temporaryAlert.remove(), 3000);
}

if (loginForm && phone && password) {
  const fields = [
    { input: phone, message: 'Vui lòng nhập số điện thoại.' },
    { input: password, message: 'Vui lòng nhập mật khẩu.' }
  ];

  const validateField = ({ input, message }) => {
    const error = document.querySelector(`#${input.id}-error`);
    const isEmpty = input.value.trim() === '';

    input.classList.toggle('field__input--invalid', isEmpty);
    input.setAttribute('aria-invalid', String(isEmpty));
    if (error) error.textContent = isEmpty ? message : '';
    return !isEmpty;
  };

  fields.forEach((field) => {
    field.input.addEventListener('input', () => validateField(field));
  });

  loginForm.addEventListener('submit', (event) => {
    const validationResults = fields.map((field) => ({ field, valid: validateField(field) }));
    const firstInvalid = validationResults.find((result) => !result.valid);
    if (firstInvalid) {
      event.preventDefault();
      firstInvalid.field.input.focus();
    }
  });
}
