import { build } from 'esbuild';
import { mkdir, writeFile, readFile, readdir } from 'node:fs/promises';
import { dirname, resolve, join } from 'node:path';
import { existsSync } from 'node:fs';

const directory = '../target/generated-resources/static/resources/editor';
await mkdir(directory, { recursive: true });
const result = await build({
  entryPoints: ['editor.js'], bundle: true, minify: true, format: 'iife',
  target: ['es2022'], outfile: `${directory}/editor.js`, metafile: true,
  legalComments: 'external'
});
await writeFile('../target/editor-metafile.json', JSON.stringify(result.metafile, null, 2));
// Mermaid for the page view (roadmap 1.3): a separate ES module with chunks, loaded only by pages with a Mermaid
// block, so the editor bundle and other pages stay small; each diagram type is its own chunk, loaded when used.
// The ELK layout engine (elkjs, EPL-2.0 or GPL-3.0) is left out so the bundle stays under permissive licenses;
// a diagram that asks for "layout: elk" reports an error instead, the other layouts work as usual.
const withoutElk = {
  name: 'without-elk',
  setup(context) {
    context.onResolve({ filter: /^elkjs(\/|$)/ }, args => ({ path: args.path, namespace: 'without-elk' }));
    context.onLoad({ filter: /.*/, namespace: 'without-elk' }, () => ({
      // Mermaid creates the engine when it loads; only an actual ELK layout fails.
      contents: "export default class { layout() { return Promise.reject(new Error('The ELK layout is not available.')); } }",
      loader: 'js'
    }));
  }
};
const mermaidResult = await build({
  entryPoints: ['mermaid-view.js'], plugins: [withoutElk], bundle: true, minify: true, format: 'esm', splitting: true,
  target: ['es2022'], outdir: `${directory}/mermaid`, chunkNames: 'chunk-[hash]', metafile: true,
  legalComments: 'external'
});
await writeFile('../target/mermaid-metafile.json', JSON.stringify(mermaidResult.metafile, null, 2));

// Ship the license texts of every package included in the generated browser bundle.
const packages = new Map();
for (const input of [...Object.keys(result.metafile.inputs), ...Object.keys(mermaidResult.metafile.inputs)]) {
  if (!input.startsWith('node_modules/')) continue;
  // The nearest package.json with a name: some packages carry nameless ones (only "type") in subfolders.
  let path = dirname(resolve(input));
  let metadata = null;
  for (;;) {
    if (existsSync(join(path, 'package.json'))) {
      metadata = JSON.parse(await readFile(join(path, 'package.json'), 'utf8'));
      if (metadata.name) break;
    }
    const parent = dirname(path);
    if (parent === path) throw new Error(`Missing package metadata for ${input}`);
    path = parent;
  }
  if (packages.has(metadata.name)) continue;
  const licenses = (await readdir(path)).filter(name => /^(license|copying)(\.|$|-)/i.test(name));
  if (!licenses.length) throw new Error(`Missing license notice for ${metadata.name}`);
  packages.set(metadata.name, `${metadata.name} ${metadata.version}\n${metadata.license || 'see the license text below'}\n\n`
    + (await Promise.all(licenses.sort().map(name => readFile(join(path, name), 'utf8')))).join('\n'));
}
await writeFile(`${directory}/THIRD-PARTY.txt`, [...packages.entries()].sort(([a], [b]) => a.localeCompare(b))
  .map(([, notice]) => notice).join('\n\n----------------------------------------\n\n'));
