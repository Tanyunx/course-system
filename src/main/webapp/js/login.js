/**
 * 登录页脚本。
 *
 * 约定：
 * - 只通过 ./api/login 访问业务，不使用绝对地址。
 * - 不提任何账号密码到 localStorage / sessionStorage / URL / 控制台。
 * - 输入值原样提交：后端按原始字符串精确匹配，因此不做 trim、不做大小写转换。
 */
(function () {
    'use strict';

    var form = document.getElementById('login-form');
    var studentIdInput = document.getElementById('studentId');
    var passwordInput = document.getElementById('password');
    var messageBox = document.getElementById('message');
    var submitButton = document.getElementById('submit-btn');

    function showMessage(text) {
        messageBox.textContent = text;
        messageBox.hidden = false;
    }

    function clearMessage() {
        messageBox.textContent = '';
        messageBox.hidden = true;
    }

    function setBusy(busy) {
        submitButton.disabled = busy;
        submitButton.textContent = busy ? '登录中…' : '登录';
    }

    form.addEventListener('submit', function (event) {
        event.preventDefault();
        clearMessage();

        // 只有空白判断时使用 trim，真正提交的仍是原始输入值。
        var studentId = studentIdInput.value;
        var password = passwordInput.value;

        if (studentId.trim() === '') {
            showMessage('请输入学号');
            studentIdInput.focus();
            return;
        }
        if (password.trim() === '') {
            showMessage('请输入密码');
            passwordInput.focus();
            return;
        }

        login(studentId, password);
    });

    async function login(studentId, password) {
        setBusy(true);
        try {
            var response = await fetch('./api/login', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                    'Accept': 'application/json'
                },
                body: new URLSearchParams({
                    studentId: studentId,
                    password: password
                }),
                credentials: 'same-origin'
            });

            var payload = null;
            try {
                payload = await response.json();
            } catch (parseError) {
                payload = null;
            }

            var code = payload && typeof payload.code === 'string' ? payload.code : '';

            if (response.status === 200 && code === 'SUCCESS') {
                passwordInput.value = '';
                window.location.replace('./courses.html');
                return;
            }

            if (response.status === 400 || code === 'INVALID_PARAMETER') {
                showMessage('学号和密码参数无效');
                return;
            }

            if (response.status === 401 || code === 'INVALID_CREDENTIALS') {
                showMessage('学号或密码错误');
                passwordInput.value = '';
                passwordInput.focus();
                return;
            }

            if (response.status === 500 || code === 'INTERNAL_ERROR') {
                showMessage('服务器内部错误，请稍后重试');
                return;
            }

            showMessage('登录失败，请稍后重试');
        } catch (networkError) {
            showMessage('网络异常，无法连接服务器');
        } finally {
            setBusy(false);
        }
    }
})();
