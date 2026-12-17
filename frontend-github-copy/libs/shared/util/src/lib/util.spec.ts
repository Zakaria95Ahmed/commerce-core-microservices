import { describe, expect, it } from 'vitest';
import { util } from './util';

describe('util', () => {
  it('should work', () => {
    expect(util()).toEqual('util');
  });
});