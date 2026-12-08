import request from './request'

/** 查询五个时代目录（名称、说明、门槛、顺序） */
export const listEras = () => request.get('/eras')
