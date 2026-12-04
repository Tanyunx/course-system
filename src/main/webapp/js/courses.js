/**
 * 课程页脚本。
 *
 * 约定：
 * - 只通过 ./api/courses 取数据，Cookie 由浏览器同源自带，脚本不读取也不保存会话标识。
 * - 所有文本用 textContent 写入，避免把响应内容当成 HTML 拼接。
 * - 未登录或会话失效时提示并返回登录页。
 */
(function () {
    'use strict';

    var loadingBox = document.getElementById('loading');
    var emptyBox = document.getElementById('empty');
    var messageBox = document.getElementById('message');
    var tableWrap = document.getElementById('table-wrap');
    var tableBody = document.getElementById('course-body');
    var countBadge = document.getElementById('count-badge');

    var COLUMN_COUNT = 6;
    var redirecting = false;

    function hideAllStates() {
        loadingBox.hidden = true;
        emptyBox.hidden = true;
        messageBox.hidden = true;
    }

    function showError(text) {
        hideAllStates();
        tableWrap.hidden = true;
        messageBox.textContent = text;
        messageBox.hidden = false;
    }

    function backToLogin(text) {
        if (redirecting) {
            return;
        }
        redirecting = true;
        showError(text);
        window.setTimeout(function () {
            window.location.replace('./index.html');
        }, 1200);
    }

    function renderCourses(courses) {
        hideAllStates();
        tableBody.textContent = '';

        if (courses.length === 0) {
            tableWrap.hidden = true;
            countBadge.hidden = true;
            emptyBox.hidden = false;
            return;
        }

        var fragment = document.createDocumentFragment();

        courses.forEach(function (course) {
            var row = document.createElement('tr');

            appendCell(row, course.courseId, '');
            appendCell(row, course.courseName, '');
            appendCell(row, course.teacherName, '');
            appendCell(row, course.credits, 'num');
            appendCell(row, course.capacity, 'num');
            appendCell(row, course.remaining, 'num');

            fragment.appendChild(row);
        });

        tableBody.appendChild(fragment);
        tableWrap.hidden = false;
        countBadge.textContent = '共 ' + courses.length + ' 门';
        countBadge.hidden = false;
    }

    function appendCell(row, value, className) {
        var cell = document.createElement('td');
        if (className) {
            cell.className = className;
        }
        cell.textContent = value === null || value === undefined ? '' : String(value);
        row.appendChild(cell);
    }

    async function loadCourses() {
        try {
            var response = await fetch('./api/courses', {
                method: 'GET',
                headers: { 'Accept': 'application/json' },
                credentials: 'same-origin'
            });

            var payload = null;
            try {
                payload = await response.json();
            } catch (parseError) {
                payload = null;
            }

            var code = payload && typeof payload.code === 'string' ? payload.code : '';

            if (response.status === 401 || code === 'UNAUTHORIZED') {
                backToLogin('登录状态已失效，请重新登录');
                return;
            }

            if (response.status === 500 || code === 'INTERNAL_ERROR') {
                showError('服务器内部错误，请稍后重试');
                return;
            }

            if (response.status !== 200 || code !== 'SUCCESS') {
                showError('课程加载失败，请稍后重试');
                return;
            }

            var courses = Array.isArray(payload.data) ? payload.data : [];
            renderCourses(courses);
        } catch (networkError) {
            showError('网络异常，无法获取课程数据');
        }
    }

    // 表格结构固定为 6 列，这里仅做一次一致性校验，避免列数被误改。
    if (document.querySelectorAll('.course-table thead th').length !== COLUMN_COUNT) {
        showError('页面结构异常');
        return;
    }

    loadCourses();
})();
