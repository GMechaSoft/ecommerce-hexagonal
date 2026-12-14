import { convertToParamMap } from '@angular/router';
import { ProductSearch, productSearchFrom, toQueryParams } from './product-search';

const defaults: ProductSearch = {
  text: null,
  category: null,
  minPrice: null,
  maxPrice: null,
  status: 'ACTIVE',
  sort: 'NAME',
  page: 0,
  size: 20,
};

describe('productSearchFrom', () => {
  it('reads every filter', () => {
    const search = productSearchFrom(
      convertToParamMap({
        q: ' cable ',
        category: 'Accesorios',
        minPrice: '10',
        maxPrice: '99.90',
        status: 'ANY',
        sort: 'PRICE_DESC',
        page: '2',
        size: '50',
      }),
    );

    expect(search).toEqual({
      text: 'cable',
      category: 'Accesorios',
      minPrice: '10',
      maxPrice: '99.90',
      status: 'ANY',
      sort: 'PRICE_DESC',
      page: 2,
      size: 50,
    });
  });

  it('uses the defaults for an empty address', () => {
    expect(productSearchFrom(convertToParamMap({}))).toEqual(defaults);
  });

  it('drops what the API would reject', () => {
    const search = productSearchFrom(
      convertToParamMap({ q: '  ', minPrice: '-5', maxPrice: '1.999', status: 'X', sort: 'Y' }),
    );

    expect(search).toEqual(defaults);
  });

  it('drops the highest price when it is below the lowest', () => {
    const search = productSearchFrom(convertToParamMap({ minPrice: '50', maxPrice: '10' }));

    expect(search.minPrice).toBe('50');
    expect(search.maxPrice).toBeNull();
  });
});

describe('toQueryParams', () => {
  it('leaves the defaults out of the address', () => {
    expect(toQueryParams(defaults)).toEqual({});
  });

  it('keeps every value that differs from the default', () => {
    const search: ProductSearch = {
      text: 'cable',
      category: 'Accesorios',
      minPrice: '10',
      maxPrice: '20',
      status: 'INACTIVE',
      sort: 'NEWEST',
      page: 1,
      size: 10,
    };

    expect(productSearchFrom(convertToParamMap(toQueryParams(search)))).toEqual(search);
  });
});
