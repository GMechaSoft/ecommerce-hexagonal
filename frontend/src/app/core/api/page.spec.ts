import { convertToParamMap } from '@angular/router';
import { DEFAULT_PAGE_SIZE, pageQueryFrom } from './page';

describe('pageQueryFrom', () => {
  it('reads the page and an offered size', () => {
    expect(pageQueryFrom(convertToParamMap({ page: '3', size: '50' }))).toEqual({
      page: 3,
      size: 50,
    });
  });

  it('starts at the first page with the default size', () => {
    expect(pageQueryFrom(convertToParamMap({}))).toEqual({ page: 0, size: DEFAULT_PAGE_SIZE });
  });

  it.each([
    ['a negative page', { page: '-1' }],
    ['a fractional page', { page: '1.5' }],
    ['text', { page: 'abc', size: 'abc' }],
    ['a size the lists do not offer', { size: '1000' }],
  ])('ignores %s', (_case, params) => {
    expect(pageQueryFrom(convertToParamMap(params))).toEqual({
      page: 0,
      size: DEFAULT_PAGE_SIZE,
    });
  });
});
