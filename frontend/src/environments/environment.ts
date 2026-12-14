/**
 * Build-time settings. Every current environment calls the API on the same origin, through the
 * `ng serve` proxy or nginx (ADR 0008); a deployment on another origin would add a replacement
 * file with an absolute URL and a `fileReplacements` entry in `angular.json`.
 */
export const environment = {
  apiBaseUrl: '/api',
};
