function fetch(url, options) {
    return _HttpResponse(__(["Http_fetch", url, JSON.stringify(options)]))
}

let Response = {
    success: function (data, data2) {
        return JSON.stringify({
            "code": 0,
            "data": data,
            "data2": data2,
        });
    },
    error: function (data) {
        return JSON.stringify({
            "code": 1,
            "data": data,
        });
    }
}

function _Blob(base64, type) {
    let data = base64 || "";
    let contentType = type || "";
    let padding = 0;
    if (data.endsWith("==")) {
        padding = 2;
    } else if (data.endsWith("=")) {
        padding = 1;
    }
    return {
        _isBlob: true,
        _base64: data,
        type: contentType,
        size: Math.max(0, Math.floor(data.length * 3 / 4) - padding),
        base64: function () {
            return data;
        },
        toString: function () {
            return data;
        }
    }
}

let Blob = {
    fromBase64: function (base64, type) {
        return _Blob(base64, type);
    }
}

function _HttpResponse(response) {
    let _headers = null;
    return {
        get request() {
            return _HttpRequest(response);
        },
        get headers() {
            if (!_headers) {
                let raw = JSON.parse(__(["HttpResponse_headers", response]));
                let proxy = {};
                for (let k in raw) {
                    proxy[k] = raw[k];
                    proxy[k.toLowerCase()] = raw[k];
                }
                _headers = proxy;
            }
            return _headers;
        },
        header: function (key) {
            return __(["HttpResponse_header", response, key]);
        },
        get status() {
            return __(["HttpResponse_status", response]);
        },
        get statusText() {
            return __(["HttpResponse_statusText", response]);
        },
        get ok() {
            return __(["HttpResponse_ok", response]);
        },
        get url() {
            return __(["HttpResponse_url", response]);
        },
        html: function (charset) {
            let text = __(["HttpResponse_text", response, charset]);
            return _HtmlElement(__(["HtmlDocument_parse", text]));
        },
        text: function (charset) {
            return __(["HttpResponse_text", response, charset]);
        },
        string: function (charset) {
            return __(["HttpResponse_text", response, charset]);
        },
        base64: function (charset) {
            return __(["HttpResponse_base64", response, charset]);
        },
        blob: function () {
            return _Blob(
                __(["HttpResponse_base64", response]),
                __(["HttpResponse_header", response, "content-type"])
            );
        },
        json: function () {
            return JSON.parse(__(["HttpResponse_text", response]));
        },
        // Đọc 1 dòng kế tiếp của body theo kiểu stream (SSE). Trả null khi hết luồng.
        // Dùng cho AI chatStream: đọc từng dòng "data: ..." rồi emit token.
        readLine: function () {
            let l = __(["HttpResponse_readLine", response]);
            return (l === undefined || l === null) ? null : l;
        },
        then: function (onFulfilled, onRejected) {
            return Promise.resolve(this).then(onFulfilled, onRejected);
        },
        catch: function (onRejected) {
            return Promise.resolve(this).catch(onRejected);
        }
    }
}

function _HttpRequest(response) {
    return {
        headers: JSON.parse(__(["HttpRequest_headers", response])),
        url: __(["HttpRequest_url", response]),
    }
}

function _HtmlElement(element) {
    if (!element || element === "") return null;
    return {
        select: function (query) {
            return _HtmlElements(__(["HtmlElement_select", element, query]));
        },
        attr: function (attribute) {
            return __(["HtmlElement_attr", element, attribute])
        },
        text: function () {
            return __(["HtmlElement_text", element]);
        },
        html: function () {
            return __(["HtmlElement_html", element]);
        },
        remove: function () {
            return __(["HtmlElement_remove", element]);
        },
        attributes: function () {
            return JSON.parse(__(["HtmlElement_attributes", element]));
        },
        toString: function () {
            return __(["HtmlElement_html", element]);
        },
    }
}

function _HtmlElements(elements) {
    return {
        length: __(["HtmlElements_size", elements]),
        size: function () {
            return __(["HtmlElements_size", elements]);
        },
        isEmpty: function () {
            return __(["HtmlElements_size", elements]) == 0;
        },
        forEach: function (callback) {
            let length = __(["HtmlElements_size", elements]);
            for (let i = 0; i < length; i++) {
                let elem = _HtmlElement(__(["HtmlElements_get", elements, i]));
                if (elem) callback(elem);
            }
        },
        map: function (callback) {
            let arr = [];
            let length = __(["HtmlElements_size", elements]);
            for (let i = 0; i < length; i++) {
                let elem = _HtmlElement(__(["HtmlElements_get", elements, i]));
                if (elem) arr.push(callback(elem));
            }
            return arr;
        },
        get: function (index) {
            let id = __(["HtmlElements_get", elements, index]);
            return id ? _HtmlElement(id) : null;
        },
        first: function () {
            let id = __(["HtmlElements_first", elements]);
            return id ? _HtmlElement(id) : null;
        },
        last: function () {
            let id = __(["HtmlElements_last", elements]);
            return id ? _HtmlElement(id) : null;
        },
        select: function (query) {
            return _HtmlElements(__(["HtmlElements_select", elements, query]));
        },
        attr: function (attribute) {
            return __(["HtmlElements_attr", elements, attribute])
        },
        text: function () {
            return __(["HtmlElements_text", elements]);
        },
        html: function () {
            return __(["HtmlElements_html", elements]);
        },
        remove: function () {
            return __(["HtmlElements_remove", elements]);
        },
        toString: function () {
            return __(["HtmlElements_html", elements]);
        },
    }
}

let Html = {
    parse: function (text) {
        return _HtmlElement(__(["HtmlDocument_parse", text]));
    }
}

let Log = {
    log: function (message) {
        return __(["Log_log", message]);
    }
}

let Qt = {
    translate: function (text, to, extras) {
        let raw = __(["Qt_translate", text, to, extras ? JSON.stringify(extras) : ""]);
        if (raw == null) return null;
        try {
            return JSON.parse(raw);
        } catch (e) {
            return null;
        }
    }
}

let Console = {
    log: function (message) {
        return __(["Log_log", message]);
    }
}

let console = Console;

let Script = {
    execute: function (script, name, input) {
        return __(["Script_execute", script, name, input]);
    },
}

let Engine = {
    newBrowser: function () {
        let nativeBrowser = __(["Engine_newBrowser"]);
        let browser = _Browser(nativeBrowser);
        browser.setUserAgent(UserAgent.system());
        return browser;
    }
}

let Graphics = {
    createCanvas: function (width, height) {
        let canvas = __(["Graphics2D_createCanvas", width, height]);
        return _Canvas(canvas);
    },
    createImage: function (base64) {
        let image = __(["Graphics2D_createImage", base64]);
        return _Image(image);
    }
}

function _Canvas(canvas) {
    return {
        drawImage: function () {
            switch (arguments.length) {
                case 3:
                    __(["Graphics2D_drawImage", canvas, arguments[0].image, arguments[1], arguments[2]]);
                    break;
                case 5:
                    __(["Graphics2D_drawImage", canvas, arguments[0].image, arguments[1], arguments[2], arguments[3], arguments[4]]);
                    break;
                case 6:
                    __(["Graphics2D_drawImage", canvas, arguments[0].image, arguments[1], arguments[2], arguments[3], arguments[4], arguments[5]]);
                    break;
                case 9:
                    __(["Graphics2D_drawImage", canvas, arguments[0].image, arguments[1], arguments[2], arguments[3], arguments[4], arguments[5], arguments[6], arguments[7], arguments[8]]);
                    break;
            }
        },

        capture: function () {
            let image = __(["Graphics2D_capture", canvas]);
            return image;
        }
    }
}

function _Image(image) {
    return {
        image: image,
        width: __(["Graphics2D_imageWidth", image]),
        height: __(["Graphics2D_imageHeight", image])
    }
}

function _Browser(browser) {
    return {
        launch: function (url, timeout) {
            let html = __(["Browser_launch", browser, url, timeout]);
            return Html.parse(html)
        },

        launchAsync: function (url) {
            __(["Browser_launchAsync", browser, url]);
        },

        loadHtml: function (baseUrl, html) {
            __(["Browser_loadHtml", browser, baseUrl, html]);
        },

        getVariable: function (name) {
            return __(["Browser_getVariable", browser, name]);
        },

        callJs: function (script, timeout) {
            return Html.parse(__(["Browser_callJs", browser, script, timeout]));
        },

        block: function (urls) {
            __(["Browser_block", browser, JSON.stringify(urls)]);
        },

        urls: function () {
            let res = __(["Browser_urls", browser]);
            let parsed = [];
            try {
                parsed = typeof res === "string" ? JSON.parse(res) : (res || []);
            } catch (e) {
                parsed = [];
            }
            parsed.toString = function () {
                return JSON.stringify(this);
            };
            return parsed;
        },

        waitUrl: function (urls, timeout) {
            let patterns = Array.isArray(urls) ? JSON.stringify(urls) : urls;
            return __(["Browser_waitUrl", browser, patterns, timeout]);
        },

        setUserAgent: function (userAgent) {
            __(["Browser_setUserAgent", browser, userAgent]);
        },

        html: function (timeout) {
            let html = __(["Browser_html", browser, timeout]);
            return Html.parse(html);
        },

        close: function () {
            __(["Browser_close", browser]);
        }
    }
}

let Http = {
    get: function (url) {
        return _HttpGet(url);
    },
    post: function (url) {
        return _HttpPost(url);
    }
}

function _HttpGet(url) {
    let options = {};
    options['method'] = "GET";
    return {
        headers: function (data) {
            options['headers'] = data;
            return this;
        },
        params: function (data) {
            options['queries'] = data;
            return this;
        },
        queries: function (data) {
            options['queries'] = data;
            return this;
        },
        timeout: function (timeout) {
            options['timeout'] = timeout;
            return this;
        },
        string: function (charset) {
            return fetch(url, options).text(charset);
        },
        text: function (charset) {
            return fetch(url, options).text(charset);
        },
        json: function () {
            return fetch(url, options).json();
        },
        blob: function () {
            return fetch(url, options).blob();
        },
        html: function (charset) {
            return fetch(url, options).html(charset);
        },
        url: function () {
            return url;
        }
    }
}

function _HttpPost(url) {
    let options = {};
    options['method'] = "POST";
    return {
        headers: function (data) {
            options['headers'] = data;
            return this;
        },
        queries: function (data) {
            options['queries'] = data;
            return this;
        },
        body: function (data) {
            options['body'] = data;
            return this;
        },
        binary: function (data, type) {
            options['body'] = Blob.fromBase64(data, type);
            return this;
        },
        timeout: function (timeout) {
            options['timeout'] = timeout;
            return this;
        },
        string: function (charset) {
            return fetch(url, options).text(charset);
        },
        text: function (charset) {
            return fetch(url, options).text(charset);
        },
        json: function () {
            return fetch(url, options).json();
        },
        blob: function () {
            return fetch(url, options).blob();
        },
        html: function (charset) {
            return fetch(url, options).html(charset);
        },
        url: function () {
            return url;
        }
    }
}

let UserAgent = {
    system: function () {
        return __(["UserAgent_system"]);
    },
    chrome: function () {
        return __(["UserAgent_chrome"]);
    },
    desktop: function () {
        return this.chrome();
    },
    android: function () {
        return __(["UserAgent_android"]);
    },
    ios: function () {
        return __(["UserAgent_ios"]);
    }
}

let localStorage = {
    setItem: function (key, value) {
        return __(["LocalStorage_setItem", key, value]);
    },
    getItem: function (key) {
        return __(["LocalStorage_getItem", key]);
    },
    removeItem: function (key) {
        return __(["LocalStorage_removeItem", key]);
    },
    clear: function () {
        __(["LocalStorage_clear"]);
    }
}

let cacheStorage = {
    setItem: function (key, value) {
        return __(["CacheStorage_setItem", key, value]);
    },
    getItem: function (key) {
        return __(["CacheStorage_getItem", key]);
    },
    removeItem: function (key) {
        return __(["CacheStorage_removeItem", key]);
    },
    clear: function () {
        return __(["CacheStorage_clear"]);
    }
}

let localCookie = {
    setCookie: function (value) {
        return __(["Cookie_set", value]);
    },
    getCookie: function () {
        return __(["Cookie_get"]);
    }
}

let localConfig = {
    getItem: function (key) {
        return __(["LocalConfig_getItem", key]);
    }
}

let localDatabase = {
    list: function (bookId, table, offset, limit) {
        let json = __(["LocalDatabase_list", bookId, table, offset == null ? 0 : offset, limit == null ? -1 : limit]);
        return json ? JSON.parse(json) : [];
    },
    search: function (bookId, table, query, offset, limit) {
        let json = __(["LocalDatabase_search", bookId, table, query == null ? "" : query, offset == null ? 0 : offset, limit == null ? -1 : limit]);
        return json ? JSON.parse(json) : [];
    },
    get: function (bookId, table, key) {
        return __(["LocalDatabase_get", bookId, table, key]);
    },
    count: function (bookId, table, query) {
        return __(["LocalDatabase_count", bookId, table, query == null ? "" : query]);
    },
    upsert: function (bookId, table, key, value) {
        return __(["LocalDatabase_upsert", bookId, table, key, value == null ? "" : String(value)]);
    },
    upsertAll: function (bookId, table, items) {
        return __(["LocalDatabase_upsertAll", bookId, table, JSON.stringify(items == null ? {} : items)]);
    },
    delete: function (bookId, table, key) {
        return __(["LocalDatabase_delete", bookId, table, key]);
    },
    clear: function (bookId, table) {
        return __(["LocalDatabase_clear", bookId, table]);
    }
}

let localBook = {
    getInfo: function () {
        let json = __(["LocalBook_getInfo"]);
        return json ? JSON.parse(json) : null;
    },
    getTableOfContent: function () {
        let json = __(["LocalBook_getTableOfContent"]);
        return json ? JSON.parse(json) : [];
    },
    getChapterContent: function (position) {
        let json = __(["LocalBook_getChapterContent", position]);
        return json ? JSON.parse(json) : null;
    },
    getNames: function () {
        let json = __(["LocalBook_getNames"]);
        return json ? JSON.parse(json) : {};
    },
    addName: function (word, replace, ignoreCase) {
        return __(["LocalBook_addName", word, replace, ignoreCase === true]);
    },
    getQtNames: function () {
        let json = __(["LocalBook_getQtNames"]);
        return json ? JSON.parse(json) : {};
    },
    addQtName: function (word, trans) {
        return __(["LocalBook_addQtName", word, trans]);
    },
    getQtVietPhrases: function () {
        let json = __(["LocalBook_getQtVietPhrases"]);
        return json ? JSON.parse(json) : {};
    },
    addQtVietPhrase: function (word, trans) {
        return __(["LocalBook_addQtVietPhrase", word, trans]);
    }
}

let ai = {
    getToolList: function () {
        let json = __(["Ai_getToolList"]);
        return json ? JSON.parse(json) : [];
    },
    executeTool: function (name, args) {
        let json = __(["Ai_executeTool", name, JSON.stringify(args || {})]);
        return json ? JSON.parse(json) : {};
    },
    emitToken: function (token) {
        return __(["Ai_emitToken", token]);
    },
    emitStatus: function (json) {
        return __(["Ai_emitStatus", json]);
    }
}

function WebSocket(url, headers) {
    let wsSocket = __(["WebSocket_create", url, JSON.stringify(headers)]);
    let socket = {
        CONNECTING: 0,
        OPEN: 1,
        CLOSING: 2,
        CLOSED: 3,
        url: url,
        headers: headers || {},
        // Live state from the app: OPEN once connect() returns, CLOSED when either
        // side ends the connection.
        get readyState() {
            return Number(__(["WebSocket_state", wsSocket]));
        },
        connect: function () {
            __(["WebSocket_connect", wsSocket]);
            return socket;
        },
        message: function () {
            return _WebSocketFrame(__(["WebSocket_message", wsSocket]));
        },
        receive: function () {
            return socket.message();
        },
        send: function (data) {
            if (typeof data === "string") {
                return socket.sendText(data);
            }
            return socket.sendBuffer(data);
        },
        sendText: function (message) {
            return __(["WebSocket_send_text", wsSocket, message]);
        },
        sendBuffer: function (data) {
            return __(["WebSocket_send_buffer", wsSocket, data]);
        },
        close: function () {
            return __(["WebSocket_close", wsSocket]);
        }
    };
    return socket;
}

function _WebSocketFrame(frame) {
    return {
        type: __(["WebSocket_frame_type", frame]),
        data: __(["WebSocket_frame_data", frame])
    }
}

function sleep(time) {
    __(["Common_sleep", time]);
}

function __(data) {
    return JSBridge.execFunction(data);
}

var browser = Engine.newBrowser();
