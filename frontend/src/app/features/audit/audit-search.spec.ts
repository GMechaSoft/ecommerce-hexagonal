import { convertToParamMap } from '@angular/router';
import { auditSearchFrom, instantRange, toQueryParams } from './audit-search';
import { ANA_ID } from './audit.page-testing';

describe('audit search', () => {
  it('reads every filter from the address', () => {
    const search = auditSearchFrom(
      convertToParamMap({
        actor: ANA_ID,
        action: 'ORDER_PLACED',
        from: '2026-12-01',
        to: '2026-12-14',
        page: '2',
        size: '50',
      }),
    );

    expect(search).toEqual({
      actorId: ANA_ID,
      action: 'ORDER_PLACED',
      from: '2026-12-01',
      to: '2026-12-14',
      page: 2,
      size: 50,
    });
    expect(toQueryParams(search)).toEqual({
      actor: ANA_ID,
      action: 'ORDER_PLACED',
      from: '2026-12-01',
      to: '2026-12-14',
      page: 2,
      size: 50,
    });
  });

  it('drops what the API would reject', () => {
    const search = auditSearchFrom(
      convertToParamMap({ actor: 'not-an-id', action: 'DROP_TABLE', from: '2026-02-30', to: 'x' }),
    );

    expect(search).toEqual({
      actorId: null,
      action: null,
      from: null,
      to: null,
      page: 0,
      size: 20,
    });
    expect(toQueryParams(search)).toEqual({});
  });

  it('keeps only the start of a range that ends before it starts', () => {
    const search = auditSearchFrom(convertToParamMap({ from: '2026-12-14', to: '2026-12-01' }));

    expect([search.from, search.to]).toEqual(['2026-12-14', null]);
  });

  it('sends whole local days, the last one included', () => {
    const search = auditSearchFrom(convertToParamMap({ from: '2026-12-01', to: '2026-12-31' }));

    expect(instantRange(search)).toEqual({
      from: new Date(2026, 11, 1).toISOString(),
      // The API excludes `to`, so it is the start of the next day: here, the next year.
      to: new Date(2027, 0, 1).toISOString(),
    });
  });
});
