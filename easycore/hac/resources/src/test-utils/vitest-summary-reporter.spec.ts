import SummaryReporter from '../../vitest-summary-reporter';

/** Everything that the reporter writes for a run with these results. */
function summary(states: string[], reason: 'passed' | 'failed' | 'interrupted'): string {
  const lines: string[] = [];
  const log = vi.spyOn(console, 'log').mockImplementation((line) => void lines.push(String(line)));
  const testModule = {
    moduleId: 'src/some.spec.ts',
    children: { allTests: () => states.map((state) => ({ result: () => ({ state }) })) },
  };
  try {
    new SummaryReporter().onTestRunEnd([testModule] as any, [], reason);
  } finally {
    log.mockRestore();
  }
  return lines.join('\n').replace(/\x1b\[\d+m/g, '');
}

describe('SummaryReporter', () => {
  it('counts the failed tests', () => {
    const text = summary(['passed', 'passed', 'failed', 'skipped'], 'failed');
    expect(text).toContain('Tests failed: 1/4');
    expect(text).toMatch(/TOTAL +2 +1 +1 +4/);
    expect(text).not.toContain('✅');
  });

  it('says that all tests passed', () => {
    expect(summary(['passed', 'passed'], 'passed')).toContain('All 2 tests passed!');
  });

  it.each(['failed', 'interrupted'] as const)('does not call a run without a failed test a success if it %s', (reason) => {
    const text = summary(['passed'], reason);
    expect(text).toContain(`Test run ${reason}`);
    expect(text).not.toContain('✅');
  });
});
