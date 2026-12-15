import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';

const [, , directory, mode] = process.argv;
const ref = process.env.GITHUB_REF;
const targets = JSON.parse(readFileSync('gradle/minecraft-targets.json', 'utf8'));
const properties = readFileSync('gradle.properties', 'utf8');
const version = properties.match(/^mod_version=(.+)$/m)?.[1];
const match = /^(\d+\.\d+\.\d+)(?:-(alpha|beta)\.\d+)?$/.exec(version);
assert(match, 'Expected mod_version like 0.1.0, 0.1.0-alpha.1 or 0.1.0-beta.1');
const channel = match[2] ?? 'release';
if (ref?.startsWith('refs/tags/') || mode === '--github') {
    assert.equal(ref, 'refs/tags/v' + version, 'Tag must match mod_version');
}
const notes = readFileSync('CHANGELOG.md', 'utf8').replaceAll('\r\n', '\n').split(/^## /m)
    .find(section => section.startsWith(version + '\n'))?.slice(version.length).trim();
assert(notes, 'Missing release notes for ' + version + ' in CHANGELOG.md');

function prepare(minecraft, target, loader) {
    const fabric = loader === 'fabric';
    const platform = fabric ? 'Fabric' : 'NeoForge';
    const number = version + '+mc' + minecraft;
    const filename = (fabric ? 'proxy-router-' : 'proxy-router-neoforge-') + number + '.jar';
    const path = join(directory ?? join(loader, 'build', minecraft, 'libs'), filename);
    const unzip = (...args) => execFileSync('unzip', args, { encoding: 'utf8', env: { PATH: process.env.PATH } });
    unzip('-tq', path);
    const entries = new Set(unzip('-Z1', path).split('\n'));
    const mixins = JSON.parse(unzip('-p', path, 'proxy-router.mixins.json'));
    const classes = mixins.client.map(name => mixins.package + '.' + name);
    const required = ['LICENSE_proxy-router', 'assets/proxy-router/icon.png', 'proxy-router.mixins.json'];
    let libraries;
    if (fabric) {
        const mod = JSON.parse(unzip('-p', path, 'fabric.mod.json'));
        assert.equal(mod.id, 'proxy-router');
        assert.equal(mod.version, number);
        assert.equal(mod.environment, 'client');
        assert.equal(mod.license, 'MIT');
        assert.equal(mod.depends.minecraft, '=' + minecraft);
        const manifest = unzip('-p', path, 'META-INF/MANIFEST.MF');
        const namespace = target.remap ? 'intermediary' : 'official';
        assert(manifest.includes('Fabric-Mapping-Namespace: ' + namespace), 'Wrong mappings in ' + filename);
        classes.push(...mod.entrypoints.client);
        required.push(mod.icon, ...mod.mixins);
        libraries = mod.jars.map(jar => jar.file);
    } else {
        const toml = target.screen === 'classic' ? 'mods.toml' : 'neoforge.mods.toml';
        const metadata = unzip('-p', path, 'META-INF/' + toml);
        for (const line of ['modId="proxy_router"', 'version="' + number + '"', 'license="MIT"',
            'config="proxy-router.mixins.json"', 'versionRange="[' + minecraft + ']"',
            'versionRange="[' + target.neoforge + ',)"']) {
            assert(metadata.split(/\r?\n/).includes(line), filename + ' is missing ' + line);
        }
        classes.push('dev.novit.mods.proxyrouter.neoforge.NeoForgeClient');
        libraries = JSON.parse(unzip('-p', path, 'META-INF/jarjar/metadata.json')).jars.map(jar => jar.path);
    }
    for (const module of ['handler-proxy', 'codec-socks', ...(target.extraNetty ?? [])]) {
        assert(libraries.some(path => path.endsWith('/netty-' + module + '-' + target.netty + '.jar')),
            filename + ' is missing netty-' + module);
    }
    required.push(...libraries, ...classes.map(name => name.replaceAll('.', '/') + '.class'));
    for (const file of required) {
        assert(entries.has(file), filename + ' is missing ' + file);
    }
    console.log('Verified', filename, channel, platform);
    return { filename, path };
}

function publishGitHub(files) {
    const tag = 'v' + version;
    const release = (...args) => execFileSync('gh', ['release', ...args], { encoding: 'utf8' });
    let existing;
    try {
        existing = JSON.parse(release('view', tag, '--json', 'isDraft,assets'));
    } catch (error) {
        if (!error.stderr?.includes('release not found')) throw error;
        release('create', tag, '--verify-tag', '--draft', '--title', 'Proxy Router ' + version,
            '--notes=' + notes, ...(channel === 'release' ? [] : ['--prerelease']));
        existing = { isDraft: true, assets: [] };
    }

    // Resume interrupted uploads without replacing an already released JAR.
    const missing = files.filter(({ filename, path }) => {
        if (!existing.assets.some(asset => asset.name === filename)) return true;
        const bytes = readFileSync(path);
        const previous = execFileSync('gh', ['release', 'download', tag, '--pattern', filename, '--output', '-'],
            { maxBuffer: bytes.length + 1 });
        assert(bytes.equals(previous), 'Different file already uploaded as ' + filename);
        return false;
    });
    if (missing.length) release('upload', tag, ...missing.map(file => file.path));
    if (existing.isDraft) release('edit', tag, '--draft=false');
    console.log('Published GitHub release', tag);
}

if (directory === '--plan') {
    console.log('version=' + version);
    console.log('targets=' + JSON.stringify(Object.keys(targets)));
} else {
    const files = Object.entries(targets).flatMap(([minecraft, target]) =>
        ['fabric', 'neoforge'].map(loader => prepare(minecraft, target, loader)));
    if (mode === '--github') publishGitHub(files);
}
