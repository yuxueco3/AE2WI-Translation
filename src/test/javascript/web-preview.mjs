import { createServer } from 'node:http';
import { readFile } from 'node:fs/promises';
import path from 'node:path';

const directory = path.resolve(process.argv[2] ?? 'build/web-test');
const types = { '.js': 'text/javascript', '.html': 'text/html', '.css': 'text/css', '.svg': 'image/svg+xml',
    '.woff2': 'font/woff2', '.woff': 'font/woff', '.png': 'image/png', '.json': 'application/json' };
const server = createServer(async (request, response) => {
    const url = new URL(request.url, 'http://localhost');
    const authenticated = url.pathname.startsWith('/terminal/');
    let resource = url.pathname.replace(/^\/(?:terminal|proxy)\//, '/');
    if (resource.startsWith('/api/')) {
        const data = resource === '/api/context'
            ? { publicMode: true, user: authenticated ? { name: 'Admin', isAdmin: true } : null,
                capabilities: {}, modVersion: '2.0.0', isOutdated: false }
            : resource === '/api/themes' ? { themes: [], defaultTheme: 'builtin:default' }
            : resource === '/api/icon-pack' ? { available: false } : [];
        response.writeHead(200, { 'Content-Type': 'application/json' });
        response.end(JSON.stringify({ status: 'OK', data }));
        return;
    }
    if (resource === '/favicon.ico') {
        response.writeHead(204).end();
        return;
    }
    if (resource === '/') resource = authenticated ? '/assets/web/index.html' : '/index.html';
    const filename = path.resolve(directory, '.' + resource);
    if (!filename.startsWith(directory + path.sep)) {
        response.writeHead(403).end();
        return;
    }
    try {
        const bytes = await readFile(filename);
        response.writeHead(200, { 'Content-Type': types[path.extname(filename)] ?? 'application/octet-stream' });
        response.end(bytes);
    } catch (error) {
        if (error.code !== 'ENOENT') console.error(error);
        response.writeHead(error.code === 'ENOENT' ? 404 : 500).end();
    }
});
server.listen(Number(process.argv[3] ?? 18766), '127.0.0.1', () => {
    console.log(`WEB_PREVIEW_READY http://127.0.0.1:${server.address().port}/ (mock API, no Minecraft connection)`);
});
