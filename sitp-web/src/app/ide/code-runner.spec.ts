import { TestBed } from '@angular/core/testing';
import {
  CodeRunner,
  STARTER_CSS,
  STARTER_HTML,
  STARTER_JS,
  buildPreviewDocument,
} from './code-runner';

describe('CodeRunner', () => {
  beforeEach(async () => {
    localStorage.removeItem('sitp-lang');
    await TestBed.configureTestingModule({ imports: [CodeRunner] }).compileComponents();
  });

  it('builds a sandboxed document and escapes closing tags', () => {
    const doc = buildPreviewDocument(
      '<h1>Hello</h1>',
      'body { color: red; }</style>',
      'console.log("</script>");',
    );

    expect(doc).toContain("default-src 'none'");
    expect(doc).toContain("script-src 'unsafe-inline'");
    expect(doc).toContain("connect-src 'none'");
    expect(doc).toContain('<h1>Hello</h1>');
    expect(doc).toContain('body { color: red; }<\\/style>');
    expect(doc).toContain('console.log("<\\/script>");');
  });

  it('renders the three panes and updates the preview on Run', () => {
    const fixture = TestBed.createComponent(CodeRunner);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    const frame = el.querySelector('iframe') as HTMLIFrameElement;
    const textarea = el.querySelector('textarea') as HTMLTextAreaElement;

    expect(frame).toBeTruthy();
    expect(frame.getAttribute('sandbox')).toBe('allow-scripts');
    expect(frame.getAttribute('referrerpolicy')).toBe('no-referrer');
    expect(frame.getAttribute('srcdoc')).toContain('Hello from SITP');
    expect(textarea.value).toBe(STARTER_HTML);

    textarea.value = '<h1>Changed</h1>';
    textarea.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    const run = Array.from(el.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'Run',
    );
    expect(run).toBeTruthy();
    run?.click();
    fixture.detectChanges();

    expect(frame.getAttribute('srcdoc')).toContain('<h1>Changed</h1>');
    expect(el.textContent).toContain('Runs: 1');
  }, 15000);

  it('switches panes and resets to the starter code', () => {
    const fixture = TestBed.createComponent(CodeRunner);
    fixture.detectChanges();

    const el = fixture.nativeElement as HTMLElement;
    const textarea = el.querySelector('textarea') as HTMLTextAreaElement;

    const cssTab = Array.from(el.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'CSS',
    );
    cssTab?.click();
    fixture.detectChanges();
    expect(textarea.value).toBe(STARTER_CSS);

    textarea.value = 'body { background: black; }';
    textarea.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    const reset = Array.from(el.querySelectorAll('button')).find(
      (button) => button.textContent?.trim() === 'Reset',
    );
    reset?.click();
    fixture.detectChanges();

    expect(textarea.value).toBe(STARTER_HTML);
    expect((el.querySelector('iframe') as HTMLIFrameElement).getAttribute('srcdoc')).toContain(
      STARTER_HTML,
    );
    expect((el.querySelector('iframe') as HTMLIFrameElement).getAttribute('srcdoc')).toContain(
      STARTER_JS,
    );
  });
});
