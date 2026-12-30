// Runs in V8, called by TypeScriptCompiler.kt. 'files' has the content of all the files by path.
function check(paths) {
    const ts = module.exports;
    const options = {
        strict: true,
        noEmit: true,
        types: [],
        lib: ['lib.es2022.d.ts'],
        target: ts.ScriptTarget.ES2022,
        module: ts.ModuleKind.ESNext,
        moduleResolution: ts.ModuleResolutionKind.Bundler,
    };
    const host = {
        fileExists: (path) => path in files,
        readFile: (path) => files[path],
        getSourceFile: (path, target) => (path in files ? ts.createSourceFile(path, files[path], target) : undefined),
        getDefaultLibFileName: () => '/lib/lib.es2022.d.ts',
        getDefaultLibLocation: () => '/lib',
        writeFile: () => {},
        getCurrentDirectory: () => '/',
        getCanonicalFileName: (path) => path,
        useCaseSensitiveFileNames: () => true,
        getNewLine: () => '\n',
    };
    return ts.getPreEmitDiagnostics(ts.createProgram(paths.split('\n'), options, host)).map((error) => {
        const position = error.file ? `${error.file.fileName}:${error.file.getLineAndCharacterOfPosition(error.start).line + 1} ` : '';
        return position + ts.flattenDiagnosticMessageText(error.messageText, ' ');
    }).join('\n');
}
