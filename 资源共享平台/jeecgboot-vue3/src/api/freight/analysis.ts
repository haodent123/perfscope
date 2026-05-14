import { defHttp } from '/@/utils/http/axios';

export interface TrendQueryParams {
  transportType?: string;
  routeCode?: string;
  areaTo?: string;
  periodStart?: string;
  periodEnd?: string;
}

export const getTrend3 = (params: TrendQueryParams) => {
  return defHttp.get({ url: '/freight/analysis/trend3', params });
};

export const getTrend4 = (params: TrendQueryParams) => {
  return defHttp.get({ url: '/freight/analysis/trend4', params });
};

export const getAreaToList = () => {
  return defHttp.get({ url: '/freight/indexRouteMapping/areaToList' });
};

export const getRoutesByAreaTo = (areaTo: string) => {
  return defHttp.get({ url: '/freight/indexRouteMapping/listByAreaTo', params: { areaTo } });
};
