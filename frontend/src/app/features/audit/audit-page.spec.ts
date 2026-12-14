import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
import { ANA_ID, auditPage, auditRecord } from './audit.page-testing';

describe('AuditPage', () => {
  let t: RoutedPageTest;
  const firstPage = '/api/audit?page=0&size=20';

  afterEach(() => t.backend.verify());

  async function open(url = '/audit', request = firstPage, items = [auditRecord()]) {
    t = await openRoutedPage(url, 'ADMIN');
    (await t.request(request)).flush(auditPage(items));
    await t.settle();
  }

  function rows(): string[] {
    return [...t.page().querySelectorAll('tr.mat-mdc-row')].map((row) =>
      [...row.querySelectorAll('td')].map(cellText).join(' | '),
    );
  }

  /** A cell's text; the details read as `key value` pairs. */
  function cellText(cell: Element): string {
    const parts = cell.querySelectorAll('dt, dd');
    const texts =
      parts.length > 0 ? [...parts].map((part) => part.textContent) : [cell.textContent];
    return texts.join(' ').replace(/\s+/g, ' ').trim();
  }

  function setDay(name: 'from' | 'to', value: string): void {
    const input = t.page().querySelector<HTMLInputElement>(`input[formcontrolname="${name}"]`);
    if (input === null) {
      throw new Error(`No ${name} input`);
    }
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  it('lists the actions with who did them, on what and the details', async () => {
    await open('/audit', firstPage, [
      auditRecord(),
      auditRecord({
        id: 'e-2',
        actorId: null,
        actorEmail: null,
        action: 'LOGIN_FAILED',
        targetType: null,
        targetId: null,
        details: { reason: 'UNKNOWN_EMAIL', email: 'x@example.com' },
      }),
    ]);

    expect(rows()).toEqual([
      expect.stringMatching(
        /^14\/12\/2026 \d\d:30:05 \| Ajuste de stock \| ana@example\.com \| Producto \| quantity 5 stock 17 type INCREASE$/,
      ),
      expect.stringMatching(
        /\| Inicio de sesión fallido \| Sistema o anónimo \| — \| email x@example\.com reason UNKNOWN_EMAIL$/,
      ),
    ]);
    expect(t.page().querySelector('td a')?.getAttribute('href')).toBe('/products/p-1');
  });

  it('filters by action and days, from the first page', async () => {
    await open('/audit?page=3', '/api/audit?page=3&size=20');

    await t.choose('action', 'Orden creada');
    setDay('from', '2026-12-01');
    setDay('to', '2026-12-14');
    t.button('Buscar').click();
    const from = new Date(2026, 11, 1).toISOString();
    const to = new Date(2026, 11, 15).toISOString();
    (await t.request(`/api/audit?page=0&size=20&action=ORDER_PLACED&from=${from}&to=${to}`)).flush(
      auditPage([]),
    );
    await t.settle();

    expect(t.router.url).toBe('/audit?action=ORDER_PLACED&from=2026-12-01&to=2026-12-14');
    expect(rows()).toEqual(['No hay acciones con estos filtros.']);
  });

  it('does not search with a range that ends before it starts', async () => {
    await open();

    setDay('from', '2026-12-14');
    setDay('to', '2026-12-01');
    t.button('Buscar').click();
    await t.settle();

    t.backend.expectNone((request) => request.url === '/api/audit');
    expect(t.page().textContent).toContain('La fecha inicial no puede ser posterior a la final.');
  });

  it('filters by the actor that is clicked, and clears it', async () => {
    await open();

    t.button('Filtrar por ana@example.com').click();
    (await t.request(`/api/audit?page=0&size=20&actorId=${ANA_ID}`)).flush(
      auditPage([auditRecord()]),
    );
    await t.settle();

    expect(t.router.url).toBe(`/audit?actor=${ANA_ID}`);
    expect(t.page().textContent).toContain('Solo las acciones de ana@example.com.');

    t.button('Ver todos los actores').click();
    (await t.request(firstPage)).flush(auditPage([]));
    await t.settle();
    expect(t.router.url).toBe('/audit');
  });

  it('is only for administrators', async () => {
    t = await openRoutedPage('/audit', 'CUSTOMER');

    expect(t.router.url).toBe('/');
  });
});
