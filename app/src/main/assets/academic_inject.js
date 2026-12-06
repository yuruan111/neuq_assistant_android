(function () {
    if (window.__nqAcad && typeof window.__nqAcad.request === 'function') {
        return 'ok';
    }
    window.__nqAcadBuf = '';
    window.__nqAcad = {
        request: function (method, relativePath, formBody) {
            try {
                var xhr = new XMLHttpRequest();
                xhr.open(method || 'GET', relativePath, false);
                if ((method || 'GET').toUpperCase() === 'POST') {
                    xhr.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded; charset=UTF-8');
                }
                xhr.send(formBody || null);
                window.__nqAcadBuf = xhr.responseText || '';
                return JSON.stringify({
                    status: xhr.status || 0,
                    length: window.__nqAcadBuf.length,
                    url: xhr.responseURL || location.href || ''
                });
            } catch (e) {
                window.__nqAcadBuf = '';
                return JSON.stringify({
                    status: 0,
                    length: 0,
                    url: location.href || '',
                    error: String(e && e.message ? e.message : e)
                });
            }
        },
        chunk: function (offset, size) {
            var buf = window.__nqAcadBuf || '';
            var start = Math.max(0, offset | 0);
            var end = Math.min(buf.length, start + (size | 0));
            return buf.substring(start, end);
        },
        clear: function () {
            window.__nqAcadBuf = '';
            return 'cleared';
        }
    };
    return 'ok';
})();
