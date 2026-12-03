import { TestBed } from '@angular/core/testing';
import { AttachedCodeRunner } from './attached-code-runner';
import { CodingDraft, CodingExercise, CodingSave } from './coding.models';

function exercise(overrides: Partial<CodingExercise> = {}): CodingExercise {
  return {
    id: 11,
    targetType: 'CHAPTER',
    chapterId: 4,
    quizId: null,
    title: 'Greeting practice',
    prompt: 'Print the greeting.',
    language: 'PYTHON',
    starterCode: 'print("Hello")',
    expectedOutput: 'Hello\nworld',
    solutionCode: 'print("Hello")\nprint("world")',
    createdAt: '2026-12-01T10:00:00',
    updatedAt: '2026-12-01T10:00:00',
    ...overrides,
  };
}

function draft(overrides: Partial<CodingDraft> = {}): CodingDraft {
  return {
    exerciseId: 11,
    code: 'print("Saved")',
    completed: true,
    completedAt: '2026-12-01T10:10:00',
    lastSavedAt: '2026-12-01T10:10:00',
    ...overrides,
  };
}

describe('AttachedCodeRunner', () => {
  beforeEach(async () => {
    localStorage.removeItem('sitp-lang');
    await TestBed.configureTestingModule({ imports: [AttachedCodeRunner] }).compileComponents();
  });

  it('compares pasted Python output without executing code', async () => {
    const fixture = TestBed.createComponent(AttachedCodeRunner);
    fixture.componentRef.setInput('exercise', exercise());
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('iframe')).toBeNull();

    const output = fixture.nativeElement.querySelector('#attached-code-output') as HTMLTextAreaElement;
    output.value = 'Hello\n  world  \n';
    output.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('#attached-code-check') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Output matches.');

    output.value = 'Goodbye';
    output.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    (fixture.nativeElement.querySelector('#attached-code-check') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Output differs.');
  });

  it('loads the saved draft and saves code with the completed flag', async () => {
    const fixture = TestBed.createComponent(AttachedCodeRunner);
    fixture.componentRef.setInput('exercise', exercise());
    fixture.componentRef.setInput('draft', draft());
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const editor = fixture.nativeElement.querySelector('#attached-code-editor') as HTMLTextAreaElement;
    expect(editor.value).toBe('print("Saved")');

    const saves: CodingSave[] = [];
    fixture.componentInstance.save.subscribe((value) => saves.push(value));

    editor.value = 'print("Changed")';
    editor.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    const checkbox = fixture.nativeElement.querySelector(
      'input[type="checkbox"]',
    ) as HTMLInputElement;
    checkbox.checked = false;
    checkbox.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('app-button button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(saves).toEqual([{ code: 'print("Changed")', completed: false }]);
  });

  it('renders a sandboxed preview for JavaScript and resets to the starter code', async () => {
    const fixture = TestBed.createComponent(AttachedCodeRunner);
    fixture.componentRef.setInput(
      'exercise',
      exercise({
        language: 'JAVASCRIPT',
        starterCode: 'document.body.textContent = "starter";',
        expectedOutput: null,
        solutionCode: null,
      }),
    );
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const iframe = fixture.nativeElement.querySelector('iframe') as HTMLIFrameElement;
    expect(iframe).toBeTruthy();
    expect(iframe.getAttribute('srcdoc')).toContain("default-src 'none'");
    expect(iframe.getAttribute('srcdoc')).toContain('document.body.textContent = "starter";');

    const editor = fixture.nativeElement.querySelector('#attached-code-editor') as HTMLTextAreaElement;
    editor.value = 'document.body.textContent = "changed";';
    editor.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('#attached-code-run') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(iframe.getAttribute('srcdoc')).toContain('document.body.textContent = "changed";');

    (fixture.nativeElement.querySelector('#attached-code-reset') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(editor.value).toBe('document.body.textContent = "starter";');
  });
});
